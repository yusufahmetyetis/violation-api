package com.yusuf.jwt_demo.simulation;

import com.yusuf.jwt_demo.tariff.VehicleClass;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

// application.yaml'daki simulation ayarları.
// enabled burada yok: onu TripGeneratorScheduler'daki anotasyon doğrudan okur.
@ConfigurationProperties(prefix = "simulation")
public record SimulationProperties(
        Duration interval,
        int maxVehiclesPerRun,
        Duration travelTimeMin,
        Duration travelTimeMax,
        double lateEntryRatio,          // 0.1 = araçların yaklaşık %10'u
        Duration lateEntryDelayMin,     // çıkıştan sonra
        Duration lateEntryDelayMax,
        Map<VehicleClass, Integer> vehicleClassWeights) {
}
