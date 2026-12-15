package com.yusuf.jwt_demo.violation;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

//API'nin dışarı verdiği ihlal. Entity değişse bile bu sözleşme ancak bilinçli olarak değiştirilir.

//Record olduğu için JSON'daki alan sırası buradaki sırayla aynıdır.

@Schema(description = "Trafik ihlali kaydı")
public record ViolationResponseDto(

        @Schema(description = "Kayıt kimliği (sunucu üretir)", example = "5",
                requiredMode = Schema.RequiredMode.REQUIRED)
        Long id,

        @Schema(description = "Araç plakası", example = "34A0000",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String plate,

        @Schema(description = "İhlal tarihi (ISO-8601, yyyy-MM-dd)", example = "2026-12-09",
                requiredMode = Schema.RequiredMode.REQUIRED)
        LocalDate date,

        @Schema(description = "Ceza tutarı (TL)", example = "23.00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        BigDecimal amount) {

    // Entity → DTO dönüşümü. Hangi alanların dışarı çıktığına burada karar verilir.
    public static ViolationResponseDto from(Violation v) {
        return new ViolationResponseDto(v.getId(), v.getPlate(), v.getDate(), v.getAmount());
    }
}

