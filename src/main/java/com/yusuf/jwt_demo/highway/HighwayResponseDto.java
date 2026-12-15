package com.yusuf.jwt_demo.highway;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// API'nin dışarı verdiği otoyol. Entity değişse bile bu sözleşme ancak bilinçli olarak değiştirilir.
// Record olduğu için JSON'daki alan sırası buradaki sırayla aynıdır.
@Schema(description = "Otoyol")
public record HighwayResponseDto(
        @Schema(description = "Kayıt kimliği (sunucu üretir)", example = "4") Long id,
        @Schema(description = "Kısa resmi numara", example = "O-7") String code,
        @Schema(description = "Otoyolun adı", example = "Kuzey Marmara Otoyolu") String name,
        @Schema(description = "İşletmeci", example = "ICA") String operator,
        @Schema(description = "Ücretlendirme tipi", example = "CLOSED") TollType tollType,
        @Schema(description = "false ise hizmet dışı (pasif)", example = "true") boolean active,
        @Schema(description = "Oluşturulma anı (sunucu atar)", example = "2026-12-03T09:00:00Z") Instant createdAt) {

    // Entity → DTO dönüşümü. Hangi alanların dışarı çıktığına burada karar verilir.
    public static HighwayResponseDto from(Highway h) {
        return new HighwayResponseDto(h.getId(), h.getCode(), h.getName(), h.getOperator(),
                h.getTollType(), h.isActive(), h.getCreatedAt());
    }
}