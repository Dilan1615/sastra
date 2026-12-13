package com.sastra.api.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Auth auth, Cors cors, Pdf pdf) {

    public record Jwt(String issuer, String secret, Duration accessTtl, Duration refreshTtl) {}

    public record Auth(boolean cookieSecure) {}

    public record Cors(String allowedOrigins) {}

    public record Pdf(long maxBytes) {}
}
