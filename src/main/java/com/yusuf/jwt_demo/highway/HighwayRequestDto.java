package com.yusuf.jwt_demo.highway;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// İstemcinin POST ve PUT'ta gönderebileceği alanlar. id, active ve createdAt sunucunun.
@Schema(description = "Otoyol ekleme / güncelleme isteği")
public record HighwayRequestDto(
        @Schema(description = "Kısa resmi numara", example = "O-7", maxLength = 10)
        @NotBlank(message = "kod boş olamaz") @Size(max = 10, message = "kod en fazla 10 karakter olabilir")
        String code,

        @Schema(description = "Otoyolun adı", example = "Kuzey Marmara Otoyolu", maxLength = 100)
        @NotBlank(message = "ad boş olamaz") @Size(max = 100, message = "ad en fazla 100 karakter olabilir")
        String name,

        @Schema(description = "İşletmeci", example = "ICA", maxLength = 100)
        @NotBlank(message = "işletmeci boş olamaz") @Size(max = 100, message = "işletmeci en fazla 100 karakter olabilir")
        String operator,

        @Schema(description = "Ücretlendirme tipi", example = "CLOSED")
        @NotNull(message = "ücretlendirme tipi zorunlu")
        TollType tollType) { }