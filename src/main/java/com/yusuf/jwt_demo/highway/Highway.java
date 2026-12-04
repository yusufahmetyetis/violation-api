package com.yusuf.jwt_demo.highway;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "highways")
@Schema(description = "Otoyol")
@JsonPropertyOrder({"id", "code", "name", "operator", "tollType", "active", "createdAt"})
public class Highway {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id'yi DB'nin sayacı üretir
    @Schema(description = "Kayıt kimliği (sunucu üretir)", example = "4", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Column(nullable = false, length = 10)
    @Schema(description = "Kısa resmi numara", example = "O-7")
    private String code;

    @Column(nullable = false, length = 100)
    @Schema(description = "Otoyolun adı", example = "Kuzey Marmara Otoyolu")
    private String name;

    @Column(nullable = false, length = 100)
    @Schema(description = "İşletmeci", example = "ICA")
    private String operator;

    @Enumerated(EnumType.STRING)          // DB'ye 0/1 değil 'CLOSED' yazısı gitsin
    @Column(name = "toll_type", nullable = false, length = 20)
    @Schema(description = "Ücretlendirme tipi", example = "CLOSED")
    private TollType tollType;

    @Column(nullable = false)
    @Schema(description = "false ise hizmet dışı (pasif)", example = "true", accessMode = Schema.AccessMode.READ_ONLY)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)   // bir kez yazılır, PUT değiştiremez
    @Schema(description = "Oluşturulma anı (sunucu atar)", example = "2026-12-03T09:00:00Z", accessMode = Schema.AccessMode.READ_ONLY)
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