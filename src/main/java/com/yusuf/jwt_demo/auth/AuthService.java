package com.yusuf.jwt_demo.auth;

import com.yusuf.jwt_demo.config.JwtConfig;
import com.yusuf.jwt_demo.config.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// Giriş (token üretimi) ve çıkış (token iptali) kuralları. Controller yalnızca isteği alıp buraya iletir.
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authManager;
    private final JwtEncoder jwtEncoder;
    private final TokenRevocationService revocations;
    private final JwtProperties jwtProperties;   // token süresi buradan; @Value yok

    public TokenResponseDto login(LoginRequestDto req) {
        // Yanlış parola veya pasif kullanıcıda burada AuthenticationException fırlar → AuthController'daki handler → 401
        Authentication auth = authManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(req.username(), req.password()));

        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))     // FACTOR_PASSWORD gibi şeyleri at
                .map(a -> a.substring("ROLE_".length())) // token'a "ADMIN" yaz; prefix'i converter geri ekler
                .toList();

        long expSeconds = jwtProperties.expirationSeconds();
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)                // iss: kim bastı (decoder bunu şart koşar)
                .subject(auth.getName())                 // sub: kim
                .issuedAt(now)                           // iat: ne zaman
                .expiresAt(now.plusSeconds(expSeconds))  // exp: ne zamana kadar geçerli
                .id(UUID.randomUUID().toString())        // jti: token'ın kimliği (kara liste için)
                .claim("roles", roles)
                .build();

        // Encoder varsayılan olarak RS256 bekler. HS256 olduğunu header'da açıkça söylüyoruz.
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        return new TokenResponseDto(token, "Bearer", expSeconds);
    }

    // Token'ı kara listeye al: süresi dolmamış olsa bile sonraki istekler 401 alır.
    public void logout(String jti, Instant expiresAt) {
        revocations.revoke(jti, expiresAt);
    }
}