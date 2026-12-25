package com.yusuf.jwt_demo.highway.plaza;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// API'nin dışarı verdiği şerit.
@Schema(description = "Şerit")
public record LaneResponseDto(
        @Schema(description = "Kayıt kimliği (sunucu üretir)", example = "1") Long id,
        @Schema(description = "Bağlı olduğu gişenin id'si", example = "1") Long plazaId,
        @Schema(description = "Şerit numarası", example = "1") short laneNo,
        @Schema(description = "Şerit tipi", example = "ENTRY") LaneType laneType,
        @Schema(description = "false ise hizmet dışı (pasif)", example = "true") boolean active,
        @Schema(description = "Oluşturulma anı (sunucu atar)", example = "2026-12-25T09:00:00Z") Instant createdAt) {

    // Entity → DTO dönüşümü. Hangi alanların dışarı çıktığına burada karar verilir.
    public static LaneResponseDto from(Lane lane) {
        return new LaneResponseDto(lane.getId(), lane.getPlaza().getId(), lane.getLaneNo(), lane.getLaneType(),
                lane.isActive(), lane.getCreatedAt());
    }
}