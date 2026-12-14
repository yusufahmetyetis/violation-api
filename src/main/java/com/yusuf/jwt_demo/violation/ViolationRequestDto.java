package com.yusuf.jwt_demo.violation;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

// İstemcinin POST'ta gönderebileceği alanlar. id sunucunun.
@Schema(description = "Yeni ihlal kaydı")
public record ViolationRequestDto(
        @Schema(description = "Araç plakası", example = "35C0001", maxLength = 15)
        @NotBlank(message = "plaka boş olamaz") @Size(max = 15, message = "plaka en fazla 15 karakter olabilir")
        String plate,

        @Schema(description = "İhlal tarihi (ISO-8601, yyyy-MM-dd)", example = "2026-11-20")
        @NotNull(message = "tarih zorunlu")
        LocalDate date,

        @Schema(description = "Ceza tutarı (TL, en fazla 2 ondalık)", example = "40.00")
        @NotNull(message = "tutar zorunlu") @Positive(message = "tutar sıfırdan büyük olmalı")
        @Digits(integer = 8, fraction = 2, message = "tutar en fazla 8 tam, 2 ondalık basamak olabilir")
        BigDecimal amount) { }
