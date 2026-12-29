package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.tariff.VehicleClass;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

// API'nin dışarı verdiği olay.
@Schema(description = "Gişe olayı")
public record PassageEventResponseDto(
        @Schema(description = "Kayıt kimliği (sunucu üretir)", example = "1") Long id,
        @Schema(description = "Olayın kimliği (gönderen üretir)") UUID eventUuid,
        @Schema(description = "Plaka", example = "34ABC123") String plate,
        @Schema(description = "KGM araç sınıfı", example = "CLASS_1") VehicleClass vehicleClass,
        @Schema(description = "Olayın şeridinin id'si", example = "1") Long laneId,
        @Schema(description = "Olayın gerçekleştiği an", example = "2027-01-15T08:30:00Z") Instant eventTime,
        @Schema(description = "Sunucuya ulaştığı an", example = "2027-01-15T09:00:00Z") Instant receivedAt,
        @Schema(description = "Eşleşme durumu", example = "PENDING") PassageEventStatus status,
        @Schema(description = "Eşleştiği geçişin id'si, eşleşmediyse null", example = "1") Long passageId) {

    // Entity → DTO dönüşümü. Şeridin ve geçişin yalnızca id'si okunur, bu yüzden ek sorgu çalışmaz.
    public static PassageEventResponseDto from(PassageEvent e) {
        return new PassageEventResponseDto(e.getId(), e.getEventUuid(), e.getPlate(), e.getVehicleClass(),
                e.getLane().getId(), e.getEventTime(), e.getReceivedAt(), e.getStatus(),
                e.getPassage() == null ? null : e.getPassage().getId());
    }
}
