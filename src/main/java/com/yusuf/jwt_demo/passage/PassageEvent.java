package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.highway.plaza.Lane;
import com.yusuf.jwt_demo.tariff.VehicleClass;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

// Olay defterinin bir satırı. Yalnızca veri taşır.
// Tablo aylara bölünmüştür ama Java tarafı bunu bilmez; id tek başına da tekrar etmediği için @Id yeterli.
// Setter yok: satırı da sonraki durum değişikliklerini de PassageEventRepository'deki sorgular yazar.
@Entity
@Table(name = "passage_events")
@Getter
@NoArgsConstructor
public class PassageEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_uuid", nullable = false, updatable = false)
    private UUID eventUuid;

    @Column(nullable = false, updatable = false, length = 15)
    private String plate;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_class", nullable = false, updatable = false, length = 10)
    private VehicleClass vehicleClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)  // şerit bilgisi ancak istenirse okunur
    @JoinColumn(name = "lane_id", nullable = false, updatable = false)
    private Lane lane;

    @Column(name = "event_time", nullable = false, updatable = false)   // olayın gerçekleştiği an
    private Instant eventTime;

    @Column(name = "received_at", nullable = false, updatable = false)  // sunucuya ulaştığı an
    private Instant receivedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PassageEventStatus status;

    @ManyToOne(fetch = FetchType.LAZY)   // eşleşene kadar null
    @JoinColumn(name = "passage_id")
    private Passage passage;
}
