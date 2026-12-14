package com.yusuf.jwt_demo.highway;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

// Yalnızca veri taşır. Kurallar (kod normalizasyonu vb.) HighwayService'te.
@Entity
@Table(name = "highways")
@Getter
@NoArgsConstructor
public class Highway {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir, setter yok
    private Long id;

    @Setter
    @Column(nullable = false, length = 10)
    private String code;

    @Setter
    @Column(nullable = false, length = 100)
    private String name;

    @Setter
    @Column(nullable = false, length = 100)
    private String operator;

    @Setter
    @Enumerated(EnumType.STRING)          // DB'ye 0/1 değil 'CLOSED' yazısı gitsin
    @Column(name = "toll_type", nullable = false, length = 20)
    private TollType tollType;

    @Setter
    @Column(nullable = false)
    private boolean active;

    @Setter
    @Column(name = "created_at", nullable = false, updatable = false)   // bir kez yazılır, sonra DB değiştirmez
    private Instant createdAt;
}