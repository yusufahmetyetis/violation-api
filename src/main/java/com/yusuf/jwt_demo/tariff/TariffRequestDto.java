package com.yusuf.jwt_demo.tariff;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

// İstemcinin POST'ta gönderebileceği alanlar. id ve createdAt sunucunun.
@Schema(description = "Tarife ekleme isteği")
public record TariffRequestDto(
        @Schema(description = "Giriş gişesinin id'si", example = "1")
        @NotNull(message = "giriş gişesi boş olamaz")
        Long entryPlazaId,

        @Schema(description = "Çıkış gişesinin id'si (aynı otoyolda, girişten farklı)", example = "2")
        @NotNull(message = "çıkış gişesi boş olamaz")
        Long exitPlazaId,

        @Schema(description = "KGM araç sınıfı", example = "CLASS_1")
        @NotNull(message = "araç sınıfı boş olamaz")
        VehicleClass vehicleClass,

        // @Digits olmazsa PostgreSQL 49.999'u hata vermeden 50.00'a yuvarlar
        @Schema(description = "Ücret (TL, en fazla 2 ondalık)", example = "49.00")
        @NotNull(message = "tutar zorunlu") @PositiveOrZero(message = "tutar negatif olamaz")
        @Digits(integer = 8, fraction = 2, message = "tutar en fazla 8 tam, 2 ondalık basamak olabilir")
        BigDecimal amount) { }
