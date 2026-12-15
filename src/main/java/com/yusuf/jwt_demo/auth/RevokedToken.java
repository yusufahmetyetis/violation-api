package com.yusuf.jwt_demo.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

// Logout ile iptal edilmiş bir token (V4__create_revoked_tokens.sql). Bir kez yazılır, değişmez: setter yok.
@Entity
@Table(name = "revoked_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)   // Hibernate için
@AllArgsConstructor                                  // new RevokedToken(jti, expiresAt): TokenRevocationService
public class RevokedToken {

    @Id
    private String jti;            // token'ın benzersiz kimliği

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;     // token'ın kendi süresi; sonrasında satır silinebilir
}
