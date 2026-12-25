package com.yusuf.jwt_demo.highway.plaza;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// İstemcinin POST'ta gönderebileceği alanlar. Gişe adresten gelir; id, active ve createdAt sunucunun.
@Schema(description = "Şerit ekleme isteği")
public record LaneRequestDto(
        @Schema(description = "Şerit numarası (gişe içinde benzersiz)", example = "1")
        @NotNull(message = "şerit numarası boş olamaz") @Positive(message = "şerit numarası 0'dan büyük olmalı")
        Short laneNo,

        @Schema(description = "Şerit tipi, sonradan değiştirilemez", example = "ENTRY")
        @NotNull(message = "şerit tipi boş olamaz")
        LaneType laneType) { }