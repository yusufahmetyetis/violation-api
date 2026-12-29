package com.yusuf.jwt_demo.simulation;

import com.yusuf.jwt_demo.highway.plaza.Lane;
import com.yusuf.jwt_demo.tariff.VehicleClass;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

// Planlanan bir yolculuk. Yalnızca veri taşır, kurallar SimulatedTripService'te.
// Plan bir kez yazılır; sonradan yalnızca entrySent ve exitSent değişir.
@Entity
@Table(name = "simulated_trips")
@Getter
@NoArgsConstructor
public class SimulatedTrip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir, setter yok
    private Long id;

    @Setter
    @Column(nullable = false, updatable = false, length = 15)
    private String plate;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_class", nullable = false, updatable = false, length = 10)
    private VehicleClass vehicleClass;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entry_lane_id", nullable = false, updatable = false)
    private Lane entryLane;

    @Setter
    @Column(name = "entry_time", nullable = false, updatable = false)      // aracın girdiği an
    private Instant entryTime;

    @Setter
    @Column(name = "entry_send_at", nullable = false, updatable = false)   // girişin deftere gönderileceği an
    private Instant entrySendAt;

    @Setter
    @Column(name = "entry_event_uuid", nullable = false, updatable = false)
    private UUID entryEventUuid;

    @Setter
    @Column(name = "entry_sent", nullable = false)
    private boolean entrySent;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exit_lane_id", nullable = false, updatable = false)
    private Lane exitLane;

    @Setter
    @Column(name = "exit_time", nullable = false, updatable = false)       // aracın çıktığı ve bilginin gönderildiği an
    private Instant exitTime;

    @Setter
    @Column(name = "exit_event_uuid", nullable = false, updatable = false)
    private UUID exitEventUuid;

    @Setter
    @Column(name = "exit_sent", nullable = false)
    private boolean exitSent;
}
