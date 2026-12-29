package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.tariff.VehicleClass;

import java.time.Instant;
import java.util.UUID;

// Gişeden gelen olay. HTTP isteği değildir: PassageEventService'i çağıran kod (ileride üreteç) doldurur.
// eventUuid'yi gönderen üretir ve tekrar gönderimde aynısını kullanır; kopya böyle anlaşılır.
public record PassageEventRequestDto(UUID eventUuid, String plate, VehicleClass vehicleClass, Long laneId,
                                     Instant eventTime) {
}
