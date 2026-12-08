package com.gokusun.prreviewer.webhook;

import com.gokusun.prreviewer.github.GitHubProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * 接收 GitHub webhook 的入口。
 *
 * <p>只在服务模式（Servlet web 应用）下创建；命令行模式不创建，因此不要求配置 webhook 密钥。
 */
@RestController
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class WebhookController {

  private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

  private final String secret;
  private final WebhookSignatureVerifier verifier = new WebhookSignatureVerifier();

  /**
   * @param properties 需要 github.webhook-secret 非空
   * @throws IllegalStateException 密钥为 null 或空白时抛出，使服务模式启动失败
   */
  public WebhookController(GitHubProperties properties) {
    String value = properties.getWebhookSecret();
    if (value == null || value.isBlank()) {
      throw new IllegalStateException(
          "github.webhook-secret 未配置，检查仓库根 .env 的 GITHUB_WEBHOOK_SECRET");
    }
    this.secret = value;
  }

  /**
   * 验签通过返回 202，失败一律返回 401。
   *
   * @param body 请求体原始字节，按原样参与验签
   * @param signature X-Hub-Signature-256 头的值，可为 null
   * @param event X-GitHub-Event 头的值，仅用于日志
   */
  @PostMapping("/api/webhook/github")
  public ResponseEntity<Void> receive(
      @RequestBody(required = false) byte[] body,
      @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
      @RequestHeader(value = "X-GitHub-Event", required = false) String event) {
    if (!verifier.verify(secret, body, signature)) {
      log.warn("webhook 验签失败，event={}", event);
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    log.info("webhook 已受理，event={}", event);
    return ResponseEntity.status(HttpStatus.ACCEPTED).build();
  }
}
