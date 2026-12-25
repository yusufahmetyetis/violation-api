package com.yusuf.jwt_demo.highway.plaza;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

// Yalnızca veri taşır. Kurallar LaneService'te olacak.
@Entity
@Table(name = "lanes")
@Getter
@NoArgsConstructor
public class Lane {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir, setter yok
    private Long id;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)  // gişe bilgisi ancak istenirse okunur
    @JoinColumn(name = "plaza_id", nullable = false, updatable = false)   // şerit başka gişeye taşınmaz
    private Plaza plaza;

    @Setter
    @Column(name = "lane_no", nullable = false)
    private short laneNo;   // DB'de SMALLINT, Java karşılığı short

    @Setter
    @Enumerated(EnumType.STRING)   // DB'ye 0/1 değil 'ENTRY' yazısı gitsin
    @Column(name = "lane_type", nullable = false, updatable = false, length = 10)   // tip sonradan değişmez
    private LaneType laneType;

    @Setter
    @Column(nullable = false)
    private boolean active;

    @Setter
    @Column(name = "created_at", nullable = false, updatable = false)   // bir kez yazılır
    private Instant createdAt;
}