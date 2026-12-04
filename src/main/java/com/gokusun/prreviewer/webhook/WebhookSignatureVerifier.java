package com.gokusun.prreviewer.webhook;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 校验 GitHub webhook 的 HMAC-SHA256 签名。
 *
 * <p>无状态纯计算，不依赖 Spring，可直接单测。
 */
public final class WebhookSignatureVerifier {

  private static final String ALGORITHM = "HmacSHA256";
  private static final String PREFIX = "sha256=";

  /**
   * 校验 X-Hub-Signature-256 请求头。
   *
   * @param secret 共享密钥；null 或空白一律判失败
   * @param body 请求体原始字节，按原样参与摘要；null 判失败
   * @param signatureHeader 请求头的值，形如 {@code sha256=<hex>}；null 判失败
   * @return true 表示签名与请求体、密钥匹配；false 表示缺失、格式非法或不匹配
   */
  public boolean verify(String secret, byte[] body, String signatureHeader) {
    if (secret == null || secret.isBlank() || body == null) {
      return false;
    }
    if (signatureHeader == null || !signatureHeader.startsWith(PREFIX)) {
      return false;
    }
    String hex = signatureHeader.substring(PREFIX.length());
    try {
      byte[] expected = hmac(secret, body);
      byte[] actual = HexFormat.of().parseHex(hex);
      return MessageDigest.isEqual(expected, actual);
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  private byte[] hmac(String secret, byte[] body) {
    try {
      Mac mac = Mac.getInstance(ALGORITHM);
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
      return mac.doFinal(body);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("HmacSHA256 在当前 JVM 不可用", e);
    }
  }
}
