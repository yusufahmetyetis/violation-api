package com.yusuf.jwt_demo.highway;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "highways")


public class Highway {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir
    private Long id;

    @Column(nullable = false, length = 10)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 100)
    private String operator;

    @Enumerated(EnumType.STRING)          // DB'ye 0/1 değil 'CLOSED' yazısı gitsin
    @Column(name = "toll_type", nullable = false, length = 20)
    private TollType tollType;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)   // bir kez yazılır, PUT değiştiremez
    private Instant createdAt;

    protected Highway() { }   // Hibernate için zorunlu, dışarıdan kullanılmasın diye protected

    // POST'ta kullanılır. active ve createdAt'ı kullanıcı değil sunucu belirler.
    public Highway(String code, String name, String operator, TollType tollType) {
        this.code = normalizeCode(code);
        this.name = name;
        this.operator = operator;
        this.tollType = tollType;
        this.active = true;
        this.createdAt = Instant.now();
    }

    // PUT'ta kullanılır. Setter yerine tek metot: hangi alanların değişebileceği burada belli.
    public void update(String code, String name, String operator, TollType tollType) {
        this.code = normalizeCode(code);
        this.name = name;
        this.operator = operator;
        this.tollType = tollType;
    }

    // DELETE'te kullanılır: kayıt silinmez, pasife çekilir.
    public void deactivate() {
        this.active = false;
    }

    // " o-7 " → "O-7". Locale.ROOT: Türkçe locale'de "i" → "İ" olmasın.
    public static String normalizeCode(String code) {
        return code == null ? null : code.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    // Jackson JSON'a çevirirken getter'ları kullanır
    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getOperator() { return operator; }
    public TollType getTollType() { return tollType; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}