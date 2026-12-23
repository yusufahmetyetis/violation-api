package com.yusuf.jwt_demo.auth;

import com.yusuf.jwt_demo.config.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Tag(name = "Auth", description = "Token alma ve iptal etme. Diğer endpoint'leri denemeden önce buradan token alın.")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/logout")
    @Operation(summary = "Çıkış yap, token'ı iptal et",
            description = """
                    Gönderilen token kara listeye alınır. Süresi dolmamış olsa bile o token'la yapılan sonraki
                    her istek **401 (Token iptal edilmiş)** alır. Kullanıcının diğer token'larını etkilemez;
                    tekrar login olunca yeni token sorunsuz çalışır.""")
    @ApiResponse(responseCode = "204", description = "Token iptal edildi (gövde yok)")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt jwt) {
        // Buraya gelen token imza/süre/issuer/kara liste kontrollerinden geçmiş, yani geçerli bir token.
        authService.logout(jwt.getId(), jwt.getExpiresAt());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    @SecurityRequirements()   // public: Swagger'da kilitsiz görünsün
    @Operation(summary = "Giriş yap, JWT al",
            description = """
                    Demo kullanıcıları:
                    | kullanıcı | parola | rol |
                    |---|---|---|
                    | admin | admin123 | ADMIN |
                    | operator | operator123 | OPERATOR |
                    | user | user123 | USER (plaka 34A0261) |
                    | pasif | pasif123 | USER, hesap pasif → 401 |
                    """)
    @ApiResponse(responseCode = "200", description = "Giriş başarılı")
    @ApiResponse(responseCode = "400", description = "Kullanıcı adı veya parola boş",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "Kullanıcı adı/parola hatalı veya hesap pasif (aynı mesaj)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public TokenResponseDto login(@Valid @RequestBody LoginRequestDto req) {
        return authService.login(req);
    }

    // Yalnızca bu controller'a özel: AuthService.login() içinde fırlayan hata buraya kadar gelir.
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> loginFailed(AuthenticationException e, HttpServletRequest request) {
        // yanlış parola ve pasif kullanıcı için AYNI mesaj: dışarıya ipucu yok
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErrorResponse.of(
                401, "Unauthorized", "Kullanıcı adı veya parola hatalı", request.getRequestURI()));
    }
}