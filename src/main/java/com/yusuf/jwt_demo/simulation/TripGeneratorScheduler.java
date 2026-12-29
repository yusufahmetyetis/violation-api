package com.yusuf.jwt_demo.simulation;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Üretecin saati. Ayrı sınıf olduğu için testlerde yalnızca bu kapatılır, üreteç elle çalıştırılır.
@Component
@ConditionalOnProperty("simulation.enabled")
@RequiredArgsConstructor
public class TripGeneratorScheduler {

    private final TripGenerator generator;

    // fixedDelay: süre önceki çalışma bitince başlar, iki çalışma üst üste binmez
    @Scheduled(fixedDelayString = "${simulation.interval}")
    public void run() {
        generator.run();
    }
}
