package com.yusuf.jwt_demo.passage;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Eşleştiricinin saati. Ayrı sınıf olduğu için testlerde yalnızca bu kapatılır, eşleştirici elle çalıştırılır.
@Component
@ConditionalOnProperty("passage.matcher.enabled")
@RequiredArgsConstructor
public class PassageMatcherScheduler {

    private final PassageMatcher matcher;

    // fixedDelay: süre önceki çalışma bitince başlar, iki çalışma üst üste binmez
    @Scheduled(fixedDelayString = "${passage.matcher.interval}")
    public void run() {
        matcher.run();
    }
}
