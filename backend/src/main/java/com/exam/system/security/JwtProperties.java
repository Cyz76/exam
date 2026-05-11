package com.exam.system.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "exam.jwt")
public class JwtProperties {
    private String secret;
    private String issuer;
    private long expirationMinutes;
}
