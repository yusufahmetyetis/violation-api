package com.yusuf.jwt_demo.highway.plaza;

import com.yusuf.jwt_demo.highway.Highway;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

// Yalnızca veri taşır. Kurallar (kod normalizasyonu vb.) PlazaService'te olacak.
@Entity
@Table(name = "plazas")
@Getter
@NoArgsConstructor
public class Plaza {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir, setter yok
    private Long id;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)  // otoyol bilgisi ancak istenirse okunur
    @JoinColumn(name = "highway_id", nullable = false, updatable = false)   // gişe başka otoyola taşınmaz
    private Highway highway;

    @Setter
    @Column(nullable = false, length = 20)
    private String code;

    @Setter
    @Column(nullable = false, length = 100)
    private String name;

    @Setter
    @Column(nullable = false)
    private boolean active;

    @Setter
    @Column(name = "created_at", nullable = false, updatable = false)   // bir kez yazılır
    private Instant createdAt;
}