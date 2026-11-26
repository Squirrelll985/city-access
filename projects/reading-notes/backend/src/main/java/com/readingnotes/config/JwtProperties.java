package com.readingnotes.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /**
     * HS256 密钥，长度至少 32 字节。
     */
    private String secret;

    /**
     * 令牌有效期（小时）。
     */
    private long expireHours = 168;

    /**
     * 签发者。
     */
    private String issuer = "reading-notes";
}
