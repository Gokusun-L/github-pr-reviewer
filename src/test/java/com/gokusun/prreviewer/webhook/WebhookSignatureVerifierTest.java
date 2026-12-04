package com.gokusun.prreviewer.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class WebhookSignatureVerifierTest {

  private static final String SECRET = "test-secret";
  private final WebhookSignatureVerifier verifier = new WebhookSignatureVerifier();

  @Test
  void knownVectorFromOpensslPasses() {
    byte[] body = utf8("{\"action\":\"opened\",\"number\":1}");
    assertThat(
            verifier.verify(
                SECRET,
                body,
                "sha256=8841a03bf73273f3da3575413e9c12fd4a2723e7e7f9cf1e834e2069a460d466"))
        .isTrue();
  }

  @Test
  void chineseBodyIsVerifiedOnRawUtf8Bytes() {
    byte[] body = utf8("{\"title\":\"修复登录问题\"}");
    assertThat(verifier.verify(SECRET, body, signature(SECRET, body))).isTrue();
  }

  @Test
  void tamperedBodyFails() {
    byte[] original = utf8("{\"number\":1}");
    String sig = signature(SECRET, original);
    assertThat(verifier.verify(SECRET, utf8("{\"number\":2}"), sig)).isFalse();
  }

  @Test
  void wrongSecretFails() {
    byte[] body = utf8("{}");
    assertThat(verifier.verify("other-secret", body, signature(SECRET, body))).isFalse();
  }

  @Test
  void headerWithoutPrefixFails() {
    byte[] body = utf8("{}");
    String hexOnly = signature(SECRET, body).substring("sha256=".length());
    assertThat(verifier.verify(SECRET, body, hexOnly)).isFalse();
  }

  @Test
  void headerWithNonHexFails() {
    assertThat(verifier.verify(SECRET, utf8("{}"), "sha256=zzzz")).isFalse();
  }

  @Test
  void headerWithOddLengthHexFails() {
    assertThat(verifier.verify(SECRET, utf8("{}"), "sha256=abc")).isFalse();
  }

  @Test
  void emptyHexFails() {
    assertThat(verifier.verify(SECRET, utf8("{}"), "sha256=")).isFalse();
  }

  @Test
  void nullHeaderFails() {
    assertThat(verifier.verify(SECRET, utf8("{}"), null)).isFalse();
  }

  @Test
  void nullBodyFails() {
    assertThat(verifier.verify(SECRET, null, "sha256=deadbeef")).isFalse();
  }

  @Test
  void blankSecretAlwaysFails() {
    byte[] body = utf8("{}");
    String anySignature = signature(SECRET, body);
    assertThat(verifier.verify("", body, anySignature)).isFalse();
    assertThat(verifier.verify("   ", body, anySignature)).isFalse();
    assertThat(verifier.verify(null, body, anySignature)).isFalse();
  }

  private static byte[] utf8(String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }

  /** 独立实现：用 JDK Mac 算签名头，不复用被测类的私有方法。 */
  private static String signature(String secret, byte[] body) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(e);
    }
  }
}
