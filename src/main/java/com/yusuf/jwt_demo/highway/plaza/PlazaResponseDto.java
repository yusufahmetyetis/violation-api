package com.yusuf.jwt_demo.highway.plaza;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// API'nin dışarı verdiği gişe.
@Schema(description = "Gişe")
public record PlazaResponseDto(
        @Schema(description = "Kayıt kimliği (sunucu üretir)", example = "1") Long id,
        @Schema(description = "Bağlı olduğu otoyolun id'si", example = "4") Long highwayId,
        @Schema(description = "Gişe kodu", example = "GEBZE") String code,
        @Schema(description = "Gişenin adı", example = "Gebze Gişeleri") String name,
        @Schema(description = "false ise hizmet dışı (pasif)", example = "true") boolean active,
        @Schema(description = "Oluşturulma anı (sunucu atar)", example = "2026-12-23T09:00:00Z") Instant createdAt) {

    // Entity → DTO dönüşümü. Hangi alanların dışarı çıktığına burada karar verilir.
    public static PlazaResponseDto from(Plaza p) {
        return new PlazaResponseDto(p.getId(), p.getHighway().getId(), p.getCode(), p.getName(),
                p.isActive(), p.getCreatedAt());
    }
}