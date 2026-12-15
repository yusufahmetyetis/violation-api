package com.yusuf.jwt_demo.user;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// API'nin dışarı verdigi kullanici. Parola hash'i bilincli olarak yok:
// Entity'yi doğrudan döndürseydik password alanı da JSON'da çıkardı.
@Schema(description = "Kullanıcı özeti (parola hash'i bilinçli olarak yok)")
public record UserResponseDto(
        @Schema(example = "user") String username,
        @Schema(description = "false ise giriş yapamaz", example = "true") boolean enabled,
        @Schema(description = "Sadece USER rolünde dolu", example = "34A0202", nullable = true) String plate,
        @Schema(example = "[\"USER\"]")List<String> roles) {

    // Entity → DTO dönüşümü. Roller AppUser'ın bir alanı değil (ayrı tabloda), bu yüzden ayrıca veriliyor.
    public static UserResponseDto from(AppUser u, List<String> roles) {
        return new UserResponseDto(u.getUsername(), u.isEnabled(), u.getPlate(), roles);
    }
}
