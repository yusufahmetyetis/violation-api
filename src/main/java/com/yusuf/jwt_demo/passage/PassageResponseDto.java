package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.tariff.VehicleClass;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

// API'nin dışarı verdiği geçiş. İstek DTO'su yok: geçişi istemci değil eşleştirici oluşturur.
@Schema(description = "Tamamlanan yolculuk")
public record PassageResponseDto(
        @Schema(description = "Kayıt kimliği (sunucu üretir)", example = "1") Long id,
        @Schema(description = "Plaka", example = "34ABC123") String plate,
        @Schema(description = "KGM araç sınıfı", example = "CLASS_1") VehicleClass vehicleClass,
        @Schema(description = "Giriş şeridinin id'si", example = "1") Long entryLaneId,
        @Schema(description = "Giriş anı", example = "2027-01-15T08:30:00Z") Instant entryTime,
        @Schema(description = "Çıkış şeridinin id'si", example = "7") Long exitLaneId,
        @Schema(description = "Çıkış anı", example = "2027-01-15T08:44:00Z") Instant exitTime,
        @Schema(description = "Ücret (TL), eşleştirme anındaki tarifeden", example = "49.00") BigDecimal amount,
        @Schema(description = "Eşleştirildiği an", example = "2027-01-15T08:50:00Z") Instant createdAt) {

    // Entity → DTO dönüşümü. Şeritlerin yalnızca id'si okunur, bu yüzden ek sorgu çalışmaz.
    public static PassageResponseDto from(Passage p) {
        return new PassageResponseDto(p.getId(), p.getPlate(), p.getVehicleClass(),
                p.getEntryLane().getId(), p.getEntryTime(), p.getExitLane().getId(), p.getExitTime(),
                p.getAmount(), p.getCreatedAt());
    }
}
