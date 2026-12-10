package com.qtsurfer.mcp;

import java.io.IOException;
import java.net.Authenticator;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * HTTP egress-proxy configuration for the MCP server.
 *
 * <p>The SDK's generated API client builds its own {@code java.net.http.HttpClient}
 * instances, and {@code HttpClient} does not read the usual proxy environment
 * variables ({@code http_proxy}/{@code https_proxy}) — nor does a GraalVM
 * native image honour {@code -Dhttps.proxyHost} JVM options. In a proxied
 * environment (corporate egress, a VM behind an HTTP proxy) the server
 * therefore failed at startup with {@code authenticate() failed: HTTP 0},
 * even with a valid API key (issue #15).
 *
 * <p>This class resolves a proxy from, in priority order:
 *
 * <ol>
 *   <li>an explicit {@code --proxy} argument / {@code QTSURFER_PROXY} env var,</li>
 *   <li>{@code https_proxy} / {@code HTTPS_PROXY}, then {@code http_proxy} /
 *       {@code HTTP_PROXY},</li>
 *   <li>JVM system properties {@code https.proxyHost}/{@code https.proxyPort}
 *       then {@code http.proxyHost}/{@code http.proxyPort} (fat-JAR mode).</li>
 * </ol>
 *
 * <p>A proxy value may be scheme-less ({@code host:3128}, as most proxy env
 * vars are), {@code http://host:port}, or carry credentials
 * ({@code http://user:pass@host:port}). Hosts listed in {@code NO_PROXY} /
 * {@code no_proxy} (or {@code http.nonProxyHosts}) bypass the proxy.
 *
 * <p>{@link #apply()} installs the resolved proxy as the JVM-default
 * {@link ProxySelector} (so every {@code HttpClient} created afterwards —
 * including the SDK's generated client — routes through it) and mirrors it
 * into the {@code http.proxyHost} / {@code https.proxyHost} system
 * properties for {@code HttpURLConnection}-based clients. It also builds a
 * {@link HttpClient} with the same selector, which {@link Main} passes to
 * the SDK via {@code AuthOptions} for the paths that honour a custom client
 * (dataset uploads).
 */
public final class ProxyConfig {

  private final InetSocketAddress address;
  private final String username;
  private final String password;
  private final List<String> noProxyHosts;

  private ProxyConfig(InetSocketAddress address, String username, String password,
      List<String> noProxyHosts) {
    this.address = address;
    this.username = username;
    this.password = password;
    this.noProxyHosts = List.copyOf(noProxyHosts);
  }

  public InetSocketAddress address() { return address; }
  public Optional<String> username() { return Optional.ofNullable(username); }
  public List<String> noProxyHosts() { return noProxyHosts; }

  /** Host (without port) of the proxy, for logging. Never includes credentials. */
  public String hostForLog() {
    return address.getHostString() + ":" + address.getPort();
  }

  /** Whether {@code host} bypasses the proxy (NO_PROXY match). */
  public boolean isNoProxy(String host) {
    if (host == null) return false;
    String h = host.toLowerCase(Locale.ROOT).strip();
    // Strip brackets from IPv6 literals such as [::1].
    if (h.startsWith("[") && h.endsWith("]")) h = h.substring(1, h.length() - 1);
    for (String entry : noProxyHosts) {
      String e = entry.toLowerCase(Locale.ROOT).strip();
      if (e.isEmpty()) continue;
      if (e.startsWith("[") && e.endsWith("]")) e = e.substring(1, e.length() - 1);
      if (e.equals(h)) return true;
      if (e.startsWith("*.")) {
        String suffix = e.substring(1); // ".example.com"
        if (h.endsWith(suffix)) return true;
      } else if (e.startsWith(".")) {
        if (h.endsWith(e)) return true;
      }
    }
    return false;
  }

  /** A {@link ProxySelector} routing through this proxy except for NO_PROXY hosts. */
  public ProxySelector selector() {
    Proxy proxy = new Proxy(Proxy.Type.HTTP, address);
    return new ProxySelector() {
      @Override
      public List<Proxy> select(URI uri) {
        if (uri == null || isNoProxy(uri.getHost())) return List.of(Proxy.NO_PROXY);
        return List.of(proxy);
      }

      @Override
      public void connectFailed(URI uri, SocketAddress sa, IOException ioe) {
        // Nothing to recover here; the HttpClient surfaces the failure.
      }
    };
  }

  /** An {@link HttpClient} that routes through this proxy (same selector as {@link #apply()}). */
  public HttpClient newHttpClient() {
    return HttpClient.newBuilder().proxy(selector()).build();
  }

  /**
   * Install this proxy as the JVM default: {@link ProxySelector#setDefault}
   * plus the {@code http.proxyHost}/{@code https.proxyHost} system
   * properties, and proxy credentials via {@link Authenticator} when the
   * proxy URL carried them. Idempotent for a given config.
   */
  public void apply() {
    ProxySelector.setDefault(selector());
    System.setProperty("http.proxyHost", address.getHostString());
    System.setProperty("http.proxyPort", Integer.toString(address.getPort()));
    System.setProperty("https.proxyHost", address.getHostString());
    System.setProperty("https.proxyPort", Integer.toString(address.getPort()));
    if (!noProxyHosts.isEmpty()) {
      System.setProperty("http.nonProxyHosts", String.join("|", noProxyHosts));
      System.setProperty("https.nonProxyHosts", String.join("|", noProxyHosts));
    }
    if (username != null) {
      String user = username;
      String pass = password == null ? "" : password;
      Authenticator.setDefault(new Authenticator() {
        @Override
        protected PasswordAuthentication getPasswordAuthentication() {
          if (getRequestorType() == RequestorType.PROXY) {
            return new PasswordAuthentication(user, pass.toCharArray());
          }
          return null;
        }
      });
    }
  }

  // ---- resolution ----------------------------------------------------------

  /**
   * Resolve a proxy from an explicit value, the process environment and the
   * JVM system properties, in the priority order documented on the class.
   * Returns empty when no proxy is configured anywhere.
   */
  public static Optional<ProxyConfig> fromEnvironment(String explicitProxy) {
    String value = firstNonBlank(explicitProxy,
        System.getenv("QTSURFER_PROXY"),
        System.getenv("QTS_PROXY"),
        System.getenv("https_proxy"),
        System.getenv("HTTPS_PROXY"),
        System.getenv("http_proxy"),
        System.getenv("HTTP_PROXY"));
    if (value == null) {
      value = fromSystemProperties();
    }
    if (value == null) return Optional.empty();
    String noProxy = firstNonBlank(System.getenv("NO_PROXY"), System.getenv("no_proxy"),
        System.getProperty("http.nonProxyHosts"), System.getProperty("https.nonProxyHosts"));
    return parse(value, noProxy);
  }

  /** Proxy from {@code https.proxyHost}/{@code http.proxyHost} system properties, if set. */
  static String fromSystemProperties() {
    String host = firstNonBlank(System.getProperty("https.proxyHost"),
        System.getProperty("http.proxyHost"));
    if (host == null) return null;
    String port = firstNonBlank(System.getProperty("https.proxyPort"),
        System.getProperty("http.proxyPort"));
    return port == null ? host : host + ":" + port;
  }

  /**
   * Parse a proxy value and a NO_PROXY list. Accepts {@code host:port},
   * {@code http://host:port}, {@code https://host:port} and
   * {@code http://user:pass@host:port}. Returns empty for a blank value.
   *
   * @throws IllegalArgumentException when the value has a host but no usable port,
   *     or is otherwise unparsable
   */
  public static Optional<ProxyConfig> parse(String proxyValue, String noProxy) {
    if (proxyValue == null || proxyValue.isBlank()) return Optional.empty();
    String raw = proxyValue.strip();
    String withScheme = raw.contains("://") ? raw : "http://" + raw;
    URI uri;
    try {
      uri = URI.create(withScheme);
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException("Invalid proxy URL: " + proxyValue, e);
    }
    String host = uri.getHost();
    if (host == null || host.isBlank()) {
      throw new IllegalArgumentException("Invalid proxy URL (no host): " + proxyValue);
    }
    int port = uri.getPort();
    if (port == -1) port = 8080;
    String username = null;
    String password = null;
    String userInfo = uri.getRawUserInfo();
    if (userInfo != null && !userInfo.isBlank()) {
      int colon = userInfo.indexOf(':');
      username = colon < 0 ? userInfo : userInfo.substring(0, colon);
      password = colon < 0 ? null : userInfo.substring(colon + 1);
    }
    return Optional.of(new ProxyConfig(new InetSocketAddress(host, port), username, password,
        parseNoProxy(noProxy)));
  }

  static List<String> parseNoProxy(String noProxy) {
    List<String> out = new ArrayList<>();
    if (noProxy == null) return out;
    for (String part : noProxy.split("[,\\s]+")) {
      if (!part.isBlank()) out.add(part.strip());
    }
    return out;
  }

  private static String firstNonBlank(String... values) {
    for (String v : values) {
      if (v != null && !v.isBlank()) return v;
    }
    return null;
  }
}
