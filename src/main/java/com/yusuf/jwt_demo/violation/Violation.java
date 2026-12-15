package com.yusuf.jwt_demo.violation;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "violations")          // schema.sql'deki tablo adı
// Yalnızca veritabanı modeli: JSON'a çevrilmez, API sözleşmesi ViolationResponseDto'da.
// Kurallar (plaka normalizasyonu) ViolationService'te.
@Getter
@NoArgsConstructor
public class Violation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir, setter yok
    private Long id;

    @Setter
    @Column(nullable = false)
    private String plate;

    @Setter
    @Column(name = "violation_date", nullable = false)   // "date" SQL'de ayrılmış kelime
    private LocalDate date;

    @Setter
    @Column(nullable = false)
    private BigDecimal amount;
}
