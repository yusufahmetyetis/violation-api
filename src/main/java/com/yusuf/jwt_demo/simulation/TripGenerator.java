package com.yusuf.jwt_demo.simulation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

// Üreteç: gişe cihazlarını taklit eder. Her çalışmada zamanı gelen olayları gönderir ve yeni araçları yola çıkarır.
// Ne zaman çalışacağını TripGeneratorScheduler belirler.
@Component
@RequiredArgsConstructor
public class TripGenerator {

    private final SimulatedTripService tripService;
    private final SimulationProperties properties;

    // İki iş ayrı transaction'dadır. Önce gönderim: planlamada hata olursa yoldaki araçlar bundan etkilenmez.
    public void run() {
        Instant now = Instant.now();
        tripService.sendDueEvents(now);
        tripService.planTrips(ThreadLocalRandom.current().nextInt(properties.maxVehiclesPerRun() + 1), now);
    }
}
