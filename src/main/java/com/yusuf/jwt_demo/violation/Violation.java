package com.yusuf.jwt_demo.violation;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

@Entity
@Table(name = "violations")          // schema.sql'deki tablo adı
// Yalnızca veritabanı modeli: JSON'a çevrilmez, API sözleşmesi ViolationResponseDto'da.
public class Violation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir
    private Long id;

    @Column(nullable = false)
    private String plate;

    @Column(name = "violation_date", nullable = false)   // "date" SQL'de ayrılmış kelime
    private LocalDate date;

    @Column(nullable = false)
    private BigDecimal amount;

    protected Violation() { }          // Hibernate için zorunlu, dışarıdan kullanılmasın diye protected

    public Violation(String plate, LocalDate date, BigDecimal amount) {   // POST'ta kullanılıyor
        this.plate = normalizePlate(plate);
        this.date = date;
        this.amount = amount;
    }

    // "34 a 0261 " → "34A0261". Sahiplik kontrolü plakayı birebir karşılaştırdığı için kayıt hep tek biçimde tutulur.
    // Locale.ROOT: Türkçe locale'de "i".toUpperCase() → "İ" olur, plaka karşılaştırması bozulur.
    public static String normalizePlate(String plate) {
        return plate == null ? null : plate.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    // ViolationResponseDto.from() ve OwnershipChecker okur
    public Long getId() { return id; }
    public String getPlate() { return plate; }
    public LocalDate getDate() { return date; }
    public BigDecimal getAmount() { return amount; }
}
