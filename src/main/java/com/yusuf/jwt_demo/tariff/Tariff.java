package com.yusuf.jwt_demo.tariff;

import com.yusuf.jwt_demo.highway.plaza.Plaza;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

// Yalnızca veri taşır. Kurallar TariffService'te.
@Entity
@Table(name = "tariffs")
@Getter
@NoArgsConstructor
public class Tariff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir, setter yok
    private Long id;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)  // gişe bilgisi ancak istenirse okunur
    @JoinColumn(name = "entry_plaza_id", nullable = false, updatable = false)
    private Plaza entryPlaza;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exit_plaza_id", nullable = false, updatable = false)
    private Plaza exitPlaza;

    @Setter
    @Enumerated(EnumType.STRING)   // DB'ye 0/1 değil 'CLASS_1' yazısı gitsin
    @Column(name = "vehicle_class", nullable = false, updatable = false, length = 10)
    private VehicleClass vehicleClass;

    @Setter
    @Column(nullable = false, precision = 10, scale = 2)   // sonradan değişebilen tek alan
    private BigDecimal amount;

    @Setter
    @Column(name = "created_at", nullable = false, updatable = false)   // bir kez yazılır
    private Instant createdAt;
}
