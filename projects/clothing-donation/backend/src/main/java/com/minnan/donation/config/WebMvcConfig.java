package com.minnan.donation.config;

import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

  private final AppProperties appProperties;

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    Path dir = Path.of(appProperties.getUploadDir()).toAbsolutePath().normalize();
    registry
        .addResourceHandler("/uploads/**")
        .addResourceLocations("file:" + dir.toString().replace("\\", "/") + "/");
  }
}
