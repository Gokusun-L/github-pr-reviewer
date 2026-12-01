package com.gokusun.prreviewer;

import com.gokusun.prreviewer.cli.RunMode;
import com.gokusun.prreviewer.github.GitHubProperties;
import com.gokusun.prreviewer.review.DeepSeekProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({GitHubProperties.class, DeepSeekProperties.class})
public class PrReviewerApplication {

  /** 按启动参数决定 web 类型后启动应用。 */
  public static void main(String[] args) {
    SpringApplication application = new SpringApplication(PrReviewerApplication.class);
    application.setWebApplicationType(
        RunMode.isCli(args) ? WebApplicationType.NONE : WebApplicationType.SERVLET);
    application.run(args);
  }
}
