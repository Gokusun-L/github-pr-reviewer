package com.gokusun.prreviewer.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gokusun.prreviewer.github.GitHubProperties;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WebhookController.class)
@EnableConfigurationProperties(GitHubProperties.class)
@TestPropertySource(
    properties = {"github.token=test-token", "github.webhook-secret=test-secret"})
class WebhookControllerTest {

  private static final String SECRET = "test-secret";

  @Autowired private MockMvc mockMvc;

  @Test
  void validSignatureReturns202() throws Exception {
    byte[] body = utf8("{\"action\":\"opened\",\"number\":1}");
    mockMvc
        .perform(
            post("/api/webhook/github")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-GitHub-Event", "pull_request")
                .header("X-Hub-Signature-256", signature(SECRET, body))
                .content(body))
        .andExpect(status().isAccepted());
  }

  @Test
  void chineseBodyReturns202() throws Exception {
    byte[] body = utf8("{\"title\":\"修复登录问题\"}");
    mockMvc
        .perform(
            post("/api/webhook/github")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Hub-Signature-256", signature(SECRET, body))
                .content(body))
        .andExpect(status().isAccepted());
  }

  @Test
  void wrongSignatureReturns401() throws Exception {
    mockMvc
        .perform(
            post("/api/webhook/github")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Hub-Signature-256", "sha256=deadbeef")
                .content(utf8("{}")))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void missingHeaderReturns401() throws Exception {
    mockMvc
        .perform(
            post("/api/webhook/github")
                .contentType(MediaType.APPLICATION_JSON)
                .content(utf8("{}")))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void malformedHeaderReturns401() throws Exception {
    mockMvc
        .perform(
            post("/api/webhook/github")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Hub-Signature-256", "sha256=zzzz")
                .content(utf8("{}")))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void emptyBodyReturns401() throws Exception {
    mockMvc
        .perform(
            post("/api/webhook/github")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Hub-Signature-256", "sha256=deadbeef"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void emptyBodyWithoutHeaderReturns401() throws Exception {
    mockMvc
        .perform(post("/api/webhook/github").contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void blankSecretFailsFast() {
    GitHubProperties properties = new GitHubProperties();
    properties.setWebhookSecret("  ");
    assertThatThrownBy(() -> new WebhookController(properties))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("github.webhook-secret");
  }

  @Test
  void controllerIsNotCreatedInNonWebContext() {
    AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    context.registerBean(
        GitHubProperties.class,
        () -> {
          GitHubProperties properties = new GitHubProperties();
          properties.setToken("test-token");
          return properties;
        });
    context.register(WebhookController.class);
    context.refresh();
    assertThat(context.getBeanNamesForType(WebhookController.class)).isEmpty();
    context.close();
  }

  private static byte[] utf8(String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }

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
