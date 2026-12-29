package com.yusuf.jwt_demo.passage;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PassageRepository extends JpaRepository<Passage, Long> {

    // GET listesi: en son çıkan üstte. Saati aynı olanlarda id sırası, sayfalar arasında kayma olmasını önler.
    Page<Passage> findAllByOrderByExitTimeDescIdDesc(Pageable pageable);

    // GET /mine: tek plakanın geçişleri
    List<Passage> findByPlateOrderByExitTimeDescIdDesc(String plate);
}
