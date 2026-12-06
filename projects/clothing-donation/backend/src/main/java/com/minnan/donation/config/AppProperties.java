package com.minnan.donation.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {
  private Jwt jwt = new Jwt();
  private String uploadDir = "uploads";

  @Getter
  @Setter
  public static class Jwt {
    private String secret = "";
    private long expirationMs = 86400000L;
  }
}
