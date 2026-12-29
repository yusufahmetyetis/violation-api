package com.yusuf.jwt_demo.highway.plaza;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface LaneRepository extends JpaRepository<Lane, Long> {

    // POST: bu gişede bu numara var mı? (pasif şeritler de sayılır)
    boolean existsByPlazaIdAndLaneNo(Long plazaId, short laneNo);

    // Gişe kapatılırken: hâlâ aktif şeridi var mı?
    boolean existsByPlazaIdAndActiveTrue(Long plazaId);

    // GET listesi: gişenin aktif şeritleri, numara sırasıyla
    List<Lane> findByPlazaIdAndActiveTrueOrderByLaneNo(Long plazaId);

    // Araç geçebilecek şeritler: şeridin, gişesinin ve otoyolunun üçü de aktif, otoyol kapalı sistem.
    // Üçüne de bakılır, çünkü otoyol pasife çekilince gişeleri ve şeritleri kendiliğinden pasif olmaz.
    @Query("""
            SELECT l FROM Lane l JOIN FETCH l.plaza p JOIN FETCH p.highway h
            WHERE l.active AND p.active AND h.active AND h.tollType = CLOSED
            """)
    List<Lane> findUsableForPassage();
}