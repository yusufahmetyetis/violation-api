package com.yusuf.jwt_demo.passage;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// application.yaml'daki passage.matcher ayarları.
// enabled ve interval burada yok: onları PassageMatcherScheduler'daki anotasyonlar doğrudan okur.
@ConfigurationProperties(prefix = "passage.matcher")
public record PassageMatcherProperties(Duration waitAfterExit, Duration expireAfter) {
}
