package com.yusuf.jwt_demo.auth;

import io.swagger.v3.oas.annotations.media.Schema;

// Login başarılıysa dönen veri.
@Schema(description = "Başarılı girişte dönen token")
public record TokenResponseDto(
        @Schema(description = "JWT. Swagger'da sağ üstteki Authorize'a yapıştırın (Bearer yazmadan).",
                example = "eyJhbGciOiJIUzI1NiJ9...") String accessToken,
        @Schema(description = "Authorization header'ında kullanılacak şema", example = "Bearer") String tokenType,
        @Schema(description = "Geçerlilik süresi (saniye)", example = "900") long expiresIn) { }