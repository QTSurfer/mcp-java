package com.qtsurfer.mcp;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.ProxySelector;
import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link ProxyConfig} — parsing and NO_PROXY matching only.
 * No network is used: {@link ProxyConfig#selector()} is exercised against
 * in-memory URIs, and {@link ProxyConfig#apply()} is tested with the
 * previous default selector restored afterwards.
 */
class ProxyConfigTest {

  private ProxySelector savedSelector;

  @AfterEach
  void restoreSelector() {
    if (savedSelector != null) ProxySelector.setDefault(savedSelector);
  }

  @Test
  void parseSchemeLessHostPort() {
    ProxyConfig cfg = ProxyConfig.parse("hatch-egress-proxy:3128", null).orElseThrow();
    assertThat(cfg.address().getHostString()).isEqualTo("hatch-egress-proxy");
    assertThat(cfg.address().getPort()).isEqualTo(3128);
    assertThat(cfg.username()).isEmpty();
  }

  @Test
  void parseHttpUrlWithCredentials() {
    ProxyConfig cfg = ProxyConfig.parse("http://user:pass@proxy.example.com:8080", null)
        .orElseThrow();
    assertThat(cfg.address().getHostString()).isEqualTo("proxy.example.com");
    assertThat(cfg.address().getPort()).isEqualTo(8080);
    assertThat(cfg.username()).hasValue("user");
  }

  @Test
  void parseBlankReturnsEmpty() {
    assertThat(ProxyConfig.parse(null, null)).isEmpty();
    assertThat(ProxyConfig.parse("   ", null)).isEmpty();
  }

  @Test
  void parseWithoutPortDefaultsTo8080() {
    ProxyConfig cfg = ProxyConfig.parse("proxy.example.com", null).orElseThrow();
    assertThat(cfg.address().getPort()).isEqualTo(8080);
  }

  @Test
  void parseWithoutHostThrows() {
    assertThatThrownBy(() -> ProxyConfig.parse("http://:3128", null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void noProxyExactAndWildcardMatch() {
    ProxyConfig cfg = ProxyConfig.parse("proxy:3128",
        "localhost,127.0.0.1,::1,[::1],*.internal.example.com,.corp.example").orElseThrow();
    assertThat(cfg.isNoProxy("localhost")).isTrue();
    assertThat(cfg.isNoProxy("127.0.0.1")).isTrue();
    assertThat(cfg.isNoProxy("::1")).isTrue();
    assertThat(cfg.isNoProxy("[::1]")).isTrue();
    assertThat(cfg.isNoProxy("app.internal.example.com")).isTrue();
    assertThat(cfg.isNoProxy("host.corp.example")).isTrue();
    assertThat(cfg.isNoProxy("api.qtsurfer.net")).isFalse();
    assertThat(cfg.isNoProxy("internal.example.com")).isFalse();
  }

  @Test
  void selectorProxiesApiHostAndBypassesLocalhost() {
    ProxyConfig cfg = ProxyConfig.parse("proxy:3128", "localhost").orElseThrow();
    ProxySelector selector = cfg.selector();
    assertThat(selector.select(URI.create("https://api.qtsurfer.net/v1/auth/token")))
        .hasSize(1)
        .first()
        .extracting(p -> p.type().name())
        .isEqualTo("HTTP");
    assertThat(selector.select(URI.create("http://localhost:8080/x")))
        .containsExactly(java.net.Proxy.NO_PROXY);
  }

  @Test
  void applyInstallsDefaultSelectorAndSystemProperties() {
    savedSelector = ProxySelector.getDefault();
    ProxyConfig cfg = ProxyConfig.parse("proxy.example.com:3128", "localhost").orElseThrow();
    cfg.apply();
    assertThat(ProxySelector.getDefault()).isNotNull();
    assertThat(ProxySelector.getDefault().select(URI.create("https://api.qtsurfer.net/v1")))
        .hasSize(1)
        .first()
        .extracting(p -> p.address().toString())
        .asString()
        .contains("3128");
    assertThat(System.getProperty("https.proxyHost")).isEqualTo("proxy.example.com");
    assertThat(System.getProperty("https.proxyPort")).isEqualTo("3128");
    assertThat(System.getProperty("http.nonProxyHosts")).contains("localhost");
  }

  @Test
  void parseNoProxySplitsOnCommasAndSpaces() {
    List<String> hosts = ProxyConfig.parseNoProxy("localhost, 127.0.0.1  example.com");
    assertThat(hosts).containsExactly("localhost", "127.0.0.1", "example.com");
    assertThat(ProxyConfig.parseNoProxy(null)).isEmpty();
  }
}
