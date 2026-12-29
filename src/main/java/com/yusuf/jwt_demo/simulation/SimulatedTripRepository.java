package com.yusuf.jwt_demo.simulation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

// NOT (entrySent AND exitSent) koşulu "yolculuk bitmedi" demektir; V13'teki index de aynı koşulla kuruludur.
public interface SimulatedTripRepository extends JpaRepository<SimulatedTrip, Long> {

    // Bu plakanın bitmemiş bir yolculuğu var mı?
    @Query("SELECT COUNT(t) > 0 FROM SimulatedTrip t WHERE t.plate = :plate AND NOT (t.entrySent AND t.exitSent)")
    boolean hasOpenTrip(String plate);

    // Gönderme zamanı gelmiş en az bir olayı olan yolculuklar
    @Query("""
            SELECT t FROM SimulatedTrip t
            WHERE NOT (t.entrySent AND t.exitSent)
              AND ((NOT t.entrySent AND t.entrySendAt <= :now) OR (NOT t.exitSent AND t.exitTime <= :now))
            ORDER BY t.id
            """)
    List<SimulatedTrip> findDue(Instant now);
}
