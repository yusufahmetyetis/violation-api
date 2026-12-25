package com.yusuf.jwt_demo.highway.plaza;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LaneRepository extends JpaRepository<Lane, Long> {

    // POST: bu gişede bu numara var mı? (pasif şeritler de sayılır)
    boolean existsByPlazaIdAndLaneNo(Long plazaId, short laneNo);

    // Gişe kapatılırken: hâlâ aktif şeridi var mı?
    boolean existsByPlazaIdAndActiveTrue(Long plazaId);

    // GET listesi: gişenin aktif şeritleri, numara sırasıyla
    List<Lane> findByPlazaIdAndActiveTrueOrderByLaneNo(Long plazaId);
}