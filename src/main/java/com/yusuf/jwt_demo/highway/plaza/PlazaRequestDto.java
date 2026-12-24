package com.yusuf.jwt_demo.highway.plaza;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// İstemcinin POST ve PUT'ta gönderebileceği alanlar. Otoyol adresten gelir; id, active ve createdAt sunucunun.
@Schema(description = "Gişe ekleme / güncelleme isteği")
public record PlazaRequestDto(
        @Schema(description = "Gişe kodu (otoyol içinde benzersiz)", example = "GEBZE", maxLength = 20)
        @NotBlank(message = "kod boş olamaz") @Size(max = 20, message = "kod en fazla 20 karakter olabilir")
        String code,

        @Schema(description = "Gişenin adı", example = "Gebze Gişeleri", maxLength = 100)
        @NotBlank(message = "ad boş olamaz") @Size(max = 100, message = "ad en fazla 100 karakter olabilir")
        String name) { }