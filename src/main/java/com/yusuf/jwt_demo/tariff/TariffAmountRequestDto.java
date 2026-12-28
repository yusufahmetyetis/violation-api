package com.yusuf.jwt_demo.tariff;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

// PUT'ta yalnızca tutar değişir. Gişeler ve sınıf burada olmadığı için istemci onları değiştiremez.
@Schema(description = "Tarife tutarı güncelleme isteği")
public record TariffAmountRequestDto(
        @Schema(description = "Yeni ücret (TL, en fazla 2 ondalık)", example = "56.00")
        @NotNull(message = "tutar zorunlu") @PositiveOrZero(message = "tutar negatif olamaz")
        @Digits(integer = 8, fraction = 2, message = "tutar en fazla 8 tam, 2 ondalık basamak olabilir")
        BigDecimal amount) { }
