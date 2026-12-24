package com.yusuf.jwt_demo.highway.plaza;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlazaRepository extends JpaRepository<Plaza, Long> {

    // POST: bu otoyolda bu kod var mı?
    boolean existsByHighwayIdAndCode(Long highwayId, String code);

    // PUT: bu otoyolda bu kodu KENDİSİ DIŞINDA kullanan var mı?
    boolean existsByHighwayIdAndCodeAndIdNot(Long highwayId, String code, Long id);

    // GET listesi: otoyolun aktif gişeleri
    List<Plaza> findByHighwayIdAndActiveTrue(Long highwayId);
}