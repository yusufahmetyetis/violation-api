package com.yusuf.jwt_demo.tariff;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

// API'nin dışarı verdiği tarife.
@Schema(description = "Tarife")
public record TariffResponseDto(
        @Schema(description = "Kayıt kimliği (sunucu üretir)", example = "1") Long id,
        @Schema(description = "Giriş gişesinin id'si", example = "1") Long entryPlazaId,
        @Schema(description = "Çıkış gişesinin id'si", example = "2") Long exitPlazaId,
        @Schema(description = "KGM araç sınıfı", example = "CLASS_1") VehicleClass vehicleClass,
        @Schema(description = "Ücret (TL)", example = "49.00") BigDecimal amount,
        @Schema(description = "Oluşturulma anı (sunucu atar)", example = "2026-12-28T09:00:00Z") Instant createdAt) {

    // Entity → DTO dönüşümü. Hangi alanların dışarı çıktığına burada karar verilir.
    public static TariffResponseDto from(Tariff t) {
        return new TariffResponseDto(t.getId(), t.getEntryPlaza().getId(), t.getExitPlaza().getId(),
                t.getVehicleClass(), t.getAmount(), t.getCreatedAt());
    }
}
