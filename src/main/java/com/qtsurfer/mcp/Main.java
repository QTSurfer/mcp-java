package com.qtsurfer.mcp;

import com.qtsurfer.api.sdk.QTSurfer;
import com.qtsurfer.api.sdk.auth.AuthOptions;
import com.qtsurfer.api.sdk.auth.AuthenticatedClient;
import com.qtsurfer.api.sdk.errors.QTSAuthError;
import com.qtsurfer.api.client.model.AuthTokenError;
import com.qtsurfer.api.client.model.AuthTokenRejected;
import com.qtsurfer.mcp.service.BacktestingServiceStub;
import com.qtsurfer.mcp.service.SdkBacktestingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * Entry point for the QTSurfer MCP server.
 *
 * <h2>Usage</h2>
 * <pre>
 *   java -jar qtsurfer-mcp-java.jar [options]
 *
 *   Options:
 *     --url    &lt;base-url&gt;  API base URL  (default: https://api.qtsurfer.net/v1
 *                           or QTS_URL env var)
 *     --apikey &lt;key&gt;       Long-lived API key (default: QTSURFER_APIKEY env var)
 *     --upload-root &lt;dir&gt;  Permit dataset upload files only beneath this directory
 *     --download-root &lt;dir&gt; Permit market-data output only beneath this directory
 *     --proxy &lt;url&gt;        HTTP egress proxy, e.g. {@code http://proxy:3128}
 *                           (default: {@code QTSURFER_PROXY}, else
 *                           {@code https_proxy}/{@code http_proxy} env vars,
 *                           else {@code https.proxyHost} JVM properties)
 *     --stub                Use the in-memory stub instead of the real SDK
 *                           (useful for local testing without a QTSurfer account)
 * </pre>
 *
 * <h2>HTTP proxy</h2>
 * {@code HttpClient} does not read proxy env vars, and a native image ignores
 * {@code -Dhttps.proxyHost} JVM options, so without this the server cannot
 * authenticate behind an HTTP egress proxy. See {@link ProxyConfig}.
 *
 * <h2>Authentication</h2>
 * The server reads a long-lived API key from {@code QTSURFER_APIKEY} (or the
 * {@code --apikey} flag) and exchanges it for a short-lived JWT via
 * {@link QTSurfer#authenticate(String)}. The SDK transparently refreshes the JWT on
 * expiry for the lifetime of the process, so the MCP server can run for days
 * without manual rotation.
 *
 * <h2>Claude Code / Claude Desktop</h2>
 * <pre>
 * {
 *   "mcpServers": {
 *     "qtsurfer": {
 *       "command": "java",
 *       "args": ["-jar", "/path/to/qtsurfer-mcp-java.jar"],
 *       "env": { "QTSURFER_APIKEY": "&lt;your-api-key&gt;" }
 *     }
 *   }
 * }
 * </pre>
 */
public class Main {

  private static final Logger log = LoggerFactory.getLogger(Main.class);

  private static final String DEFAULT_URL = "https://api.qtsurfer.net/v1";

  /** Counts how many times an authenticated session is minted — used by tests. */
  static final java.util.concurrent.atomic.AtomicInteger authCount =
      new java.util.concurrent.atomic.AtomicInteger();

  public static void main(String[] args) {
    int exit = run(args);
    if (exit != 0) System.exit(exit);
  }

  /**
   * Testable entry point. Returns the process exit code instead of calling
   * {@link System#exit(int)} so tests can assert on the failure-path without
   * killing the JVM.
   */
  static int run(String[] args) {
    injectBundledIntermediates();
    if (hasFlag(args, "--help") || hasFlag(args, "-h")) {
      printUsage();
      return 0;
    }

    String url    = getArg(args, "--url",    env("QTS_URL", DEFAULT_URL));
    String apikey = getArg(args, "--apikey", env("QTSURFER_APIKEY", null));
    String uploadRoot = getArg(args, "--upload-root", env("QTSURFER_UPLOAD_ROOT", null));
    String downloadRoot = getArg(args, "--download-root", env("QTSURFER_DOWNLOAD_ROOT", null));
    String proxyArg = getArg(args, "--proxy", env("QTSURFER_PROXY", null));
    boolean stub  = hasFlag(args, "--stub");

    // Install the egress proxy (if any) BEFORE any HttpClient is created:
    // the SDK's generated client builds its own clients, which pick up the
    // JVM-default ProxySelector installed here. Must precede authenticate().
    java.util.Optional<ProxyConfig> proxy;
    try {
      proxy = ProxyConfig.fromEnvironment(proxyArg);
    } catch (IllegalArgumentException e) {
      System.err.println("error: invalid proxy: " + e.getMessage());
      return 2;
    }
    proxy.ifPresent(p -> {
      p.apply();
      log.info("Using HTTP proxy {} (NO_PROXY: {})", p.hostForLog(),
          p.noProxyHosts().isEmpty() ? "(none)" : String.join(",", p.noProxyHosts()));
    });

    McpServerRunner runner;
    if (stub) {
      log.info("Starting with in-memory stub (no backend connection)");
      runner = new McpServerRunner(new BacktestingServiceStub(), "stub");
    } else {
      if (apikey == null || apikey.isBlank()) {
        System.err.println(
            "error: QTSURFER_APIKEY env var (or --apikey flag) is required.");
        System.err.println(
            "       Issue an API key via the QTSurfer web app, then set it");
        System.err.println(
            "       in your MCP client config as { \"QTSURFER_APIKEY\": \"...\" }.");
        return 2;
      }
      log.info("Connecting to QTSurfer API at {}", url);
      AuthenticatedClient qts;
      try {
        qts = authenticate(apikey, url, proxy);
      } catch (QTSAuthError e) {
        System.err.println("error: authentication failed: " + e.getMessage());
        String hint = e.getAuthTokenRejected()
            .map(AuthTokenRejected::getError)
            .map(Main::authenticationHint)
            .orElseGet(() -> e.getAuthTokenError()
            .map(AuthTokenError::getCode)
            .map(Main::authenticationHint)
            .orElse("Verify QTSURFER_APIKEY is configured for " + url));
        System.err.println("       " + hint);
        return 3;
      }
      try {
        runner = new McpServerRunner(
            new SdkBacktestingService(qts, url, uploadRoot == null ? null : Path.of(uploadRoot),
                downloadRoot == null ? null : Path.of(downloadRoot)), url);
      } catch (IllegalArgumentException e) {
        System.err.println("error: invalid upload root: " + e.getMessage());
        return 4;
      }
    }

    Runtime.getRuntime().addShutdownHook(new Thread(runner::close, "mcp-shutdown"));
    runner.run();
    return 0;
  }

  static String authenticationHint(AuthTokenError.CodeEnum code) {
    if (code == AuthTokenError.CodeEnum.APIKEY_WITHOUT_SCOPES) {
      return "This deployment requires scopes: create an API key with at least one resource/action scope in the web app.";
    }
    return "Verify QTSURFER_APIKEY is a valid, unrevoked API key.";
  }

  static String authenticationHint(AuthTokenRejected.ErrorEnum error) {
    return "Verify QTSURFER_APIKEY is present and valid; the API does not distinguish missing, unknown, revoked, or expired keys.";
  }

  /**
   * Single point that mints an authenticated session — kept as a static method
   * so the auth-count assertion in unit tests has one well-defined call site.
   * The SDK handles refresh-on-401 internally for the lifetime of the returned
   * {@link AuthenticatedClient}.
   */
  static AuthenticatedClient authenticate(String apikey, String baseUrl) {
    return authenticate(apikey, baseUrl, java.util.Optional.empty());
  }

  static AuthenticatedClient authenticate(String apikey, String baseUrl,
      java.util.Optional<ProxyConfig> proxy) {
    authCount.incrementAndGet();
    AuthOptions.Builder builder = AuthOptions.builder().baseUrl(baseUrl);
    // The SDK honours a custom HttpClient for dataset uploads (and the
    // compile client); the generated API client instead picks up the
    // JVM-default ProxySelector installed in run(), so both paths are
    // covered only when the caller applied the proxy before this call.
    proxy.ifPresent(p -> builder.httpClient(p.newHttpClient()));
    return QTSurfer.authenticate(apikey, builder.build());
  }

  /**
   * GraalVM native images cannot AIA-chase at runtime. When the server omits an
   * intermediate CA from its TLS chain, the handshake fails with HTTP 0.
   * This method loads bundled intermediate certs and adds them as trust anchors
   * in a composite SSLContext set as the JVM default, so HttpClient picks them up.
   */
  private static void injectBundledIntermediates() {
    try {
      KeyStore extras = KeyStore.getInstance(KeyStore.getDefaultType());
      extras.load(null, null);
      int added = 0;
      for (String name : new String[]{"google-we1"}) {
        try (InputStream in = Main.class.getResourceAsStream("/tls/" + name + ".pem")) {
          if (in == null) continue;
          X509Certificate cert = (X509Certificate)
              CertificateFactory.getInstance("X.509").generateCertificate(in);
          extras.setCertificateEntry(name, cert);
          added++;
        }
      }
      if (added == 0) return;

      TrustManagerFactory platformTmf = TrustManagerFactory.getInstance(
          TrustManagerFactory.getDefaultAlgorithm());
      platformTmf.init((KeyStore) null);
      X509TrustManager platformTm = (X509TrustManager) platformTmf.getTrustManagers()[0];

      TrustManagerFactory extrasTmf = TrustManagerFactory.getInstance(
          TrustManagerFactory.getDefaultAlgorithm());
      extrasTmf.init(extras);
      X509TrustManager extrasTm = (X509TrustManager) extrasTmf.getTrustManagers()[0];

      SSLContext ctx = SSLContext.getInstance("TLS");
      ctx.init(null, new TrustManager[]{new X509TrustManager() {
        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType)
            throws java.security.cert.CertificateException {
          platformTm.checkClientTrusted(chain, authType);
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType)
            throws java.security.cert.CertificateException {
          try {
            platformTm.checkServerTrusted(chain, authType);
          } catch (java.security.cert.CertificateException e) {
            extrasTm.checkServerTrusted(chain, authType);
          }
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
          return platformTm.getAcceptedIssuers();
        }
      }}, null);
      SSLContext.setDefault(ctx);
      log.debug("Injected {} bundled intermediate CA(s) into SSLContext", added);
    } catch (Exception e) {
      log.warn("Failed to inject bundled TLS intermediates: {}", e.getMessage());
    }
  }

  private static void printUsage() {
    System.out.print(
        "\n"
        + "    ██████    ███████████  █████████                          ██████                    \n"
        + "  ███░░░░███ ░█░░░███░░░█ ███░░░░░███                        ███░░███                   \n"
        + " ███    ░░███░   ░███  ░ ░███    ░░░  █████ ████ ████████   ░███ ░░░   ██████  ████████ \n"
        + "░███     ░███    ░███    ░░█████████ ░░███ ░███ ░░███░░███ ███████    ███░░███░░███░░███\n"
        + "░███   ██░███    ░███     ░░░░░░░░███ ░███ ░███  ░███ ░░░ ░░░███░    ░███████  ░███ ░░░ \n"
        + "░░███ ░░████     ░███     ███    ░███ ░███ ░███  ░███       ░███     ░███░░░   ░███     \n"
        + " ░░░██████░██    █████   ░░█████████  ░░████████ █████      █████    ░░██████  █████    \n"
        + "   ░░░░░░ ░░    ░░░░░     ░░░░░░░░░    ░░░░░░░░ ░░░░░      ░░░░░      ░░░░░░  ░░░░░     \n"
        + "\n");
    String commit = BuildInfo.GIT_COMMIT.equals("dev") ? "" : "-" + BuildInfo.GIT_COMMIT;
    String buildTime = BuildInfo.BUILD_TIME.isEmpty() ? "" : "  build: " + BuildInfo.BUILD_TIME;
    System.out.println(McpServerRunner.SERVER_NAME + " " + McpServerRunner.SERVER_VERSION
        + commit + buildTime);
    System.out.println();
    System.out.println("Usage:");
    System.out.println("  java -jar qtsurfer-mcp-java.jar [options]   (fat JAR)");
    System.out.println("  ./qtsurfer-mcp [options]                     (native binary)");
    System.out.println();
    System.out.println("Options:");
    System.out.println("  --url    <base-url>  API base URL (default: " + DEFAULT_URL + ")");
    System.out.println("                       Override with QTS_URL env var");
    System.out.println("  --apikey <key>       Long-lived API key");
    System.out.println("                       (default: QTSURFER_APIKEY env var)");
    System.out.println("  --upload-root <dir>  Permit dataset upload files only beneath this directory");
    System.out.println("                       (default: QTSURFER_UPLOAD_ROOT; disabled when absent)");
    System.out.println("  --download-root <dir> Permit market-data output only beneath this directory");
    System.out.println("                       (default: QTSURFER_DOWNLOAD_ROOT; disabled when absent)");
    System.out.println("  --proxy <url>        HTTP egress proxy, e.g. http://proxy:3128");
    System.out.println("                       (default: QTSURFER_PROXY, else https_proxy/http_proxy");
    System.out.println("                       env vars, else https.proxyHost JVM properties;");
    System.out.println("                       NO_PROXY/no_proxy hosts bypass it)");
    System.out.println("  --stub               Use in-memory stub (no backend required)");
    System.out.println("  --help               Print this message and exit");
    System.out.println();
    System.out.println("MCP transport: stdio (stdin/stdout JSON-RPC 2.0)");
  }

  private static String getArg(String[] args, String flag, String defaultValue) {
    for (int i = 0; i < args.length - 1; i++) {
      if (flag.equals(args[i])) return args[i + 1];
    }
    return defaultValue;
  }

  private static boolean hasFlag(String[] args, String flag) {
    for (String arg : args) {
      if (flag.equals(arg)) return true;
    }
    return false;
  }

  private static String env(String name, String defaultValue) {
    String v = System.getenv(name);
    return (v != null && !v.isBlank()) ? v : defaultValue;
  }
}
