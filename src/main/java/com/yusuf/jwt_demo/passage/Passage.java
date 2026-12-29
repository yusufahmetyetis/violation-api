package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.highway.plaza.Lane;
import com.yusuf.jwt_demo.tariff.VehicleClass;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

// Tamamlanan bir yolculuk. Yalnızca veri taşır, kurallar PassageService'te.
// Bir kez yazılır ve değişmez, bu yüzden bütün sütunlar updatable = false.
@Entity
@Table(name = "passages")
@Getter
@NoArgsConstructor
public class Passage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir, setter yok
    private Long id;

    @Setter
    @Column(nullable = false, updatable = false, length = 15)
    private String plate;

    @Setter
    @Enumerated(EnumType.STRING)   // DB'ye 0/1 değil 'CLASS_1' yazısı gitsin
    @Column(name = "vehicle_class", nullable = false, updatable = false, length = 10)
    private VehicleClass vehicleClass;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)  // şerit bilgisi ancak istenirse okunur
    @JoinColumn(name = "entry_lane_id", nullable = false, updatable = false)
    private Lane entryLane;

    @Setter
    @Column(name = "entry_time", nullable = false, updatable = false)
    private Instant entryTime;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exit_lane_id", nullable = false, updatable = false)
    private Lane exitLane;

    @Setter
    @Column(name = "exit_time", nullable = false, updatable = false)
    private Instant exitTime;

    @Setter
    @Column(nullable = false, updatable = false, precision = 10, scale = 2)   // tarifeden kopyalanan ücret
    private BigDecimal amount;

    @Setter
    @Column(name = "created_at", nullable = false, updatable = false)   // eşleştirildiği an
    private Instant createdAt;
}
