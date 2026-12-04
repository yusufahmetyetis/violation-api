package com.yusuf.jwt_demo.highway;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// SQL yazmıyoruz: Spring metot adından sorguyu kendisi üretir.
public interface HighwayRepository extends JpaRepository<Highway, Long> {

    // SELECT ... WHERE code = ?  → POST'ta "bu kod var mı?"
    boolean existsByCode(String code);

    // SELECT ... WHERE code = ? AND id <> ?  → PUT'ta "bu kodu KENDİSİ DIŞINDA kullanan var mı?"
    boolean existsByCodeAndIdNot(String code, Long id);

    // SELECT ... WHERE active = true  → GET listesi
    List<Highway> findByActiveTrue();
}