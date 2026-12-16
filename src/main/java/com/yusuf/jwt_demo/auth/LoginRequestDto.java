package com.yusuf.jwt_demo.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

// İstemcinin login için gönderdiği veri.
@Schema(description = "Giriş bilgileri")
public record LoginRequestDto(
        @Schema(example = "admin") @NotBlank(message = "kullanıcı adı boş olamaz") String username,
        @Schema(example = "admin123") @NotBlank(message = "parola boş olamaz") String password) { }