# Otoyol geçiş simülasyonu: mimari akış tasarımı

> **Durum:** Tasarım, 23 Aralık 2026'da son kararlara göre yeniden yazıldı. Gişe (`Plaza`), Şerit (`Lane`), Tarife (`Tariff`), Örnek veri (V10), Olay defteri (`PassageEvent`), Eşleştirici ile geçiş (`PassageMatcher`, `Passage`) ve Üreteç (`TripGenerator`, `SimulatedTrip`) tamamlandı. Bölüm 10'daki yedi adımın hepsi bitti.
> Önceki adım: [highway-plan.md](highway-plan.md) (Otoyol, tamamlandı).

## 1. Ne yapıyoruz?

Bir araç otoyola bir gişeden girer, 10–20 dakika sonra başka bir gişeden çıkar. Program bu hareketleri kendisi üretir, girişle çıkışı eşleştirir ve ücretiyle birlikte kaydeder.

```mermaid
flowchart LR
    U["Üreteç<br/>gişe cihazlarını taklit eder"] --> D["Olay defteri<br/>passage_events"]
    D --> E["Eşleştirici<br/>olay saatine göre sıralar"]
    T["Tarife"] --> E
    E --> G["Geçişler<br/>passages"]
    G --> A["API<br/>listeleme"]
```

Temel fikir: **"olayı kaydetmek" ile "yolculuğu oluşturmak" ayrı işlerdir.** Giriş bilgisi çıkıştan sonra ulaşsa bile veri kaybolmaz.

### Kapsam

| Var | Yok |
|---|---|
| Kapalı sistem: bir gişeden giriş, başka gişeden çıkış | Köprü gibi tek noktalı geçiş |
| Gişe, şerit, araç sınıfı, tarife | Ödeme, bakiye, ceza |
| Rastgele giriş anları, 10–20 dk yolculuk | HGS etiketi, kamera, plaka okuma |
| Geç ulaşan giriş bilgisi | Otoyollar arası geçiş |
| Olay defterini aylara bölme (partition) | TimescaleDB, Kafka, mikroservis |

## 2. Kararlar

### Verilenler

| Konu | Karar |
|---|---|
| Simülasyon | `@Scheduled` üreteç, gerçek zamanlı çalışır |
| Yol tipi | Yalnızca kapalı sistem (`CLOSED`) |
| Yolculuk süresi | Araç başına 10–20 dakika arası rastgele |
| Araç sınıfı | KGM 1–6. sınıf, enum |
| Sonuç | Her geçiş başarılı sayılır |
| Ücretin bulunması | Giriş gişesi, çıkış gişesi ve araç sınıfına göre hazır fiyat tutan tarife tablosu. Mesafeden hesap yapılmaz (28.12.2026) |
| İki yönün ücreti | Her yön ayrı satırdır (Gebze→İzmit ve İzmit→Gebze). Örnek veride iki yöne aynı fiyat yazılır (28.12.2026) |
| Kullanılacak gişeler | Şimdilik yalnızca iki gişe: araç birinden girer, diğerinden çıkar. Tablolar daha fazla gişeye açıktır (28.12.2026) |
| Örnek ağdaki şeritler | Her gişede 2 giriş (1, 2) ve 2 çıkış (3, 4) şeridi. Biri pasife çekilse de gişe çalışmaya devam eder (28.12.2026) |
| Tarifesi olmayan çift | Geçiş oluşmaz, olaylar bekler, loga uyarı yazılır. Fiyat 24 saat içinde girilirse geçiş sonraki çalışmada oluşur (28.12.2026) |
| Fiyat değişikliği | Tabloda yalnızca güncel fiyat durur, zam gelince tutar güncellenir. Fiyat geçmişi saklanmaz (28.12.2026) |
| Pasif gişe veya otoyol | Yeni tarife eklenemez (409). Var olan tarifenin tutarı güncellenebilir ve listede kalır (28.12.2026) |
| Sırası karışan olaylar | Olay defteri + ayrı eşleştirici |
| Olay defterinin yeri | PostgreSQL, `event_time`'a göre aylık partition |
| Ay parçaları | Migration ile Aralık 2026 – Aralık 2027 (13 parça) + `DEFAULT` parça (29.12.2026) |
| Plaka normalizasyonu | Ortak `plate.PlateNormalizer`. `violation` ve `passage` onu kullanır, birbirini tanımaz (29.12.2026) |
| Eşleştiricinin süreleri | 2 dakikada bir çalışır, çıkış ulaştıktan sonra 5 dakika bekler. İkisi de ayardan değişir (29.12.2026) |
| Kullanıcının plakası | `UserService.plateOf`. `violation` ve `passage` onu kullanır (29.12.2026) |
| Planlanan çıkış | Ayrı `simulated_trips` tablosunda durur (29.12.2026) |
| Üretecin süreleri | 10 saniyede bir çalışır. Geç giriş bilgisi çıkıştan 1–10 dakika sonra gönderilir, süre rastgeledir. Hepsi ayardan değişir (29.12.2026) |
| Gişenin adı | `Plaza` |
| Paketler | Gişe ve şerit, `highway` altındaki `highway.plaza` paketinde (bölüm 3) |
| Hata sınıfları | Tekrar eden değer için `Duplicate…Exception`, durum çelişkisi için paket başına tek `…ConflictException` |

### Tarife araştırmasının bulguları (28.12.2026)

Bu bir demo olduğu için gerçek sistemle genel uyum yeterlidir, fiyatların birebir aynı olması gerekmez.

**Araç sınıfları** ([Yönetmelik](https://www.mevzuat.gov.tr/mevzuat?MevzuatNo=16136&MevzuatTur=7&MevzuatTertip=5) madde 5, RG 14.05.2012, son değişiklik 05.06.2025; [KGM HGS sayfası](https://www.kgm.gov.tr/Sayfalar/KGM/SiteTr/Otoyollar/HGS.aspx)):

| Sınıf | Tanım |
|---|---|
| `CLASS_1` | 2 akslı, aks arası 3,20 m'den kısa (otomobil gibi) |
| `CLASS_2` | 2 akslı, aks arası 3,20 m ve üstü |
| `CLASS_3` | 3 akslı |
| `CLASS_4` | 4 ve 5 akslı |
| `CLASS_5` | 6 ve daha fazla akslı |
| `CLASS_6` | Motosiklet. Numarası en büyük ama ücreti en düşük sınıftır |

**Ücret nasıl belirleniyor?** KGM mesafe, trafik, araç sınıfı ve tünel/köprü gibi yapılara göre hesaplar (madde 6), sonucu gişe çifti ve sınıf başına hazır fiyat olarak yayımlar. Formülün katsayıları Ek-1'dedir, incelenmedi.

**O-4 örneği:** Gebze – Doğu İzmit, 54,55 km ([KGM tablosu](https://www.kgm.gov.tr/SiteCollectionDocuments/KGMdocuments/Otoyollar/OtoyolKopruUcret/2026Gecis_Ucret/5-AnadoluOtoyoluCamlica-Akinci.pdf), 01.01.2026'dan itibaren, KDV dahil):

| Sınıf | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|
| TL | 49 | 56 | 102 | 148 | 168 | 20 |

**İki yön:** O-4 tablosunda her çift için tek fiyat vardır; iki yönün aynı olduğu buradan çıkarılmıştır, açıkça yazan bir cümle bulunamadı. O-7'de ise fark olabilir: Kınalı→Silivri 65 TL, Silivri→Kınalı 105 TL, 1. sınıf ([KGM tablosu](https://www.kgm.gov.tr/SiteCollectionDocuments/KGMdocuments/Otoyollar/OtoyolKopruUcret/2026Gecis_Ucret/14-KMOAvrupaKinali-Odayeri.pdf), 01.07.2026'dan itibaren).

**Tarifesi olmayan çift:** Resmî bir kural bulunamadı. Yönetmelikteki "en uzak mesafe ücreti" (madde 10) başka durumlar içindir: sürücüden kaynaklanan giriş/çıkış bilgisi eksikliği, aynı gişeden çıkış, 12 saati aşan yolculuk.

## 3. Paketler ve kod düzeni

Projede her konunun kendi paketi var (`auth`, `user`, `violation`, `highway`). Yeni yapılar da aynı düzeni izler. Gişe ve şerit otoyolun parçası olduğu için `highway` altında durur:

```
highway/      Highway, TollType                       (var)
  plaza/      Plaza, Lane, LaneType
tariff/       Tariff, VehicleClass
passage/      PassageEvent, Passage, eşleştirici
plate/        PlateNormalizer (violation ile ortak plaka kuralı)
simulation/   TripGenerator (üreteç), SimulatedTrip, SimulationProperties
```

**Kural: bağımlılık tek yönlüdür.** Alttaki paket üsttekini tanır, üstteki alttakini tanımaz:

```
simulation → passage → tariff → highway.plaza → highway
             passage → plate ← violation
             passage → user  ← violation
```

Bu yüzden `HighwayService` gişelere bakmaz. Otoyol pasife çekildiğinde gişeleri tek tek kapatmak gerekmez: **otoyol, gişe ve şeridin üçü de aktif değilse** üreteç o şeridi seçmez.

### Kodlama kuralları

Mevcut Highway kodundaki düzen aynen sürer.

| Katman | Görevi |
|---|---|
| Controller | İsteği alır, `@Valid` ile doğrular, Service'i çağırır. Kural içermez. |
| Service | İş kuralları ve `@Transactional` burada. Dışarıya yalnızca DTO verir. |
| Repository | Veritabanı sorguları |
| Entity | Yalnızca veri taşır |
| DTO | `record`: `…RequestDto` ve `…ResponseDto` |

- **Lombok:** Entity'de `@Getter`, `@NoArgsConstructor` ve değişebilen alanlarda `@Setter`. Service ve Controller'da `@RequiredArgsConstructor`. Entity'de `@Data` kullanılmaz.
- **Tablolar:** Flyway migration ile kurulur. Çalışmış migration değiştirilmez.
- **Okunabilirlik:** Bir metot bir iş yapar ve adı ne yaptığını söyler. Yorum "ne"yi değil "neden"i anlatır. İhtiyaç doğmadan soyutlama eklenmez.

## 4. Tablolar

```mermaid
erDiagram
    highways ||--o{ plazas : "içerir"
    plazas ||--o{ lanes : "içerir"
    plazas ||--o{ tariffs : "giriş ve çıkış gişesi"
    lanes ||--o{ passage_events : "olayın şeridi"
    lanes ||--o{ passages : "giriş ve çıkış şeridi"
    passages |o--o{ passage_events : "eşleşen olaylar"
    lanes ||--o{ simulated_trips : "planlanan şeritler"
```

Bütün tablolarda `id` (`BIGINT IDENTITY`) bulunur.

### `plazas`: gişe

| Sütun | Tip | Kural |
|---|---|---|
| `highway_id` | `BIGINT` | `highways`'e FK |
| `code` | `VARCHAR(20)` | Otoyol içinde benzersiz (`uk_plazas_highway_code`). `" gebze "` → `"GEBZE"` |
| `name` | `VARCHAR(100)` | Zorunlu |
| `active` | `BOOLEAN` | Varsayılan `TRUE` |
| `created_at` | `TIMESTAMPTZ` | Sunucu atar |

### `lanes`: şerit

| Sütun | Tip | Kural |
|---|---|---|
| `plaza_id` | `BIGINT` | `plazas`'a FK |
| `lane_no` | `SMALLINT` | 0'dan büyük, gişe içinde benzersiz (`uk_lanes_plaza_lane_no`) |
| `lane_type` | `VARCHAR(10)` | `ENTRY` veya `EXIT`. Sonradan değiştirilemez |
| `active` | `BOOLEAN` | Varsayılan `TRUE` |
| `created_at` | `TIMESTAMPTZ` | Sunucu atar |

### `tariffs`: tarife

| Sütun | Tip | Kural |
|---|---|---|
| `entry_plaza_id`, `exit_plaza_id` | `BIGINT` | `plazas`'a FK |
| `vehicle_class` | `VARCHAR(10)` | `CLASS_1` … `CLASS_6` |
| `amount` | `NUMERIC(10,2)` | 0 veya üstü |
| `created_at` | `TIMESTAMPTZ` | Sunucu atar |

Giriş gişesi, çıkış gişesi ve sınıf üçlüsü benzersizdir (`uk_tariffs_route_class`). Her yön ayrı satır olduğu için iki gişe arasında 2 yön × 6 sınıf = 12 satır bulunur.

**Bilinen sınır:** Fiyat değişmeden önce çıkan ama değiştikten sonra eşleştirilen araca yeni fiyat yazılır. Demo için kabul edildi.

### `passage_events`: olay defteri

| Sütun | Tip | Kural |
|---|---|---|
| `event_uuid` | `UUID` | Olayın kimliği. Aynı olay iki kez gelirse ikincisi yok sayılır |
| `plate` | `VARCHAR(15)` | Normalize |
| `vehicle_class` | `VARCHAR(10)` | `CLASS_1` … `CLASS_6` |
| `lane_id` | `BIGINT` | `lanes`'e FK. Giriş mi çıkış mı olduğu şeridin tipinden bellidir |
| `event_time` | `TIMESTAMPTZ` | **Olayın gerçekleştiği an** |
| `received_at` | `TIMESTAMPTZ` | **Sunucuya ulaştığı an** |
| `status` | `VARCHAR(10)` | `PENDING`, `MATCHED`, `UNMATCHED` |
| `passage_id` | `BIGINT` | Eşleşince dolar, `passages`'a FK |

Şu an içeride olan araçlar, bu tabloda `PENDING` durumundaki giriş olaylarıdır.

### `passages`: tamamlanan yolculuk

| Sütun | Tip | Kural |
|---|---|---|
| `plate`, `vehicle_class` | | Olaydan gelir |
| `entry_lane_id`, `entry_time` | | Zorunlu |
| `exit_lane_id`, `exit_time` | | Zorunlu, çıkış girişten sonra |
| `amount` | `NUMERIC(10,2)` | Tarifeden **kopyalanır**: tarife değişince eski yolculuğun ücreti değişmez |
| `created_at` | `TIMESTAMPTZ` | Eşleştirildiği an |

Yalnızca tamamlanan yolculuklar yazıldığı için yarım satır ve durum sütunu yoktur.

### `simulated_trips`: planlanan yolculuk

| Sütun | Tip | Kural |
|---|---|---|
| `plate`, `vehicle_class` | | Olaylara aynen geçer |
| `entry_lane_id`, `entry_time` | | Zorunlu |
| `entry_send_at` | `TIMESTAMPTZ` | Girişin deftere gönderileceği an. Geç bilgide çıkıştan sonradır |
| `exit_lane_id`, `exit_time` | | Zorunlu, çıkış girişten sonra. Çıkış hep zamanında gönderilir |
| `entry_event_uuid`, `exit_event_uuid` | `UUID` | Olayların kimliği planla birlikte üretilir; tekrar gönderilen olay kopya sayılır |
| `entry_sent`, `exit_sent` | `BOOLEAN` | Varsayılan `FALSE` |

İki olayı da gönderilen yolculuk bitmiştir. Bir plakanın aynı anda en fazla bir bitmemiş yolculuğu olur (`uk_simulated_trips_open_plate`).

## 5. Olay defterinin bölünmesi (partition)

Uygulama tek bir `passage_events` tablosu görür. PostgreSQL satırları aylara göre ayrı parçalarda tutar ve tarih koşulu olan sorgularda yalnızca ilgili aylara bakar.

```sql
CREATE TABLE passage_events (
    id            BIGINT GENERATED BY DEFAULT AS IDENTITY,
    event_uuid    UUID        NOT NULL,
    plate         VARCHAR(15) NOT NULL,
    vehicle_class VARCHAR(10) NOT NULL,
    lane_id       BIGINT      NOT NULL REFERENCES lanes (id),
    event_time    TIMESTAMPTZ NOT NULL,
    received_at   TIMESTAMPTZ NOT NULL,
    status        VARCHAR(10) NOT NULL DEFAULT 'PENDING',

    CONSTRAINT pk_passage_events PRIMARY KEY (id, event_time),
    CONSTRAINT uk_passage_events_uuid UNIQUE (event_uuid, event_time),
    CONSTRAINT ck_passage_events_status CHECK (status IN ('PENDING', 'MATCHED', 'UNMATCHED'))
) PARTITION BY RANGE (event_time);

CREATE TABLE passage_events_2027_01 PARTITION OF passage_events
    FOR VALUES FROM ('2027-01-01 00:00:00+00') TO ('2027-02-01 00:00:00+00');

CREATE TABLE passage_events_default PARTITION OF passage_events DEFAULT;

CREATE INDEX ix_passage_events_pending ON passage_events (plate, event_time)
    WHERE status = 'PENDING';
```

Bilinmesi gerekenler:

- **Tablo baştan bölünmüş kurulur.** Normal bir tablo sonradan doğrudan bölünmüş tabloya çevrilemez.
- **Benzersizlik kuralları `event_time`'ı içermek zorundadır.** PostgreSQL'in kuralı budur. Tekrar gönderilen olayın saati de aynı olduğu için kopya yine yakalanır.
- **Entity sade kalır.** `id` tek başına da tekrar etmediği için Java tarafında yalnızca `@Id Long id` yazılır.
- **Sınırlar UTC yazılır (`+00`).** Yoksa sınır, sunucunun saat dilimine göre kayar.
- **`DEFAULT` parça emniyet kemeridir.** Parçası açılmamış ayın olayı kaybolmaz, oraya düşer. Ama o aya ait satır varken ayın parçası açılamaz, bu yüzden aylar önceden açılır.

## 6. Eşleştirici

2 dakikada bir çalışır (süreler `application.yaml`'da, `passage.matcher` altında):

1. `PENDING` olayları plakaya göre gruplar ve **`event_time`'a göre** sıralar.
2. Bir girişin hemen ardından aynı otoyolda bir çıkış geliyorsa ikisi bir yolculuktur.
3. Çıkış ulaştıktan sonra 5 dakika bekler, çünkü araya girecek geç bir olay yolda olabilir.
4. Tarifeden ücreti bulur (yoksa geçiş yazmaz, olayları `PENDING` bırakır ve loga uyarı yazar), `passages`'a yolculuğu yazar, iki olayı `MATCHED` yapar. Üçü tek transaction'dadır.
5. Ulaştıktan sonra 24 saat eşleşmeyen olay `UNMATCHED` olur ve listede görünür. Süre `received_at`'ten sayılır.

### Geç gelen giriş örneği

| Saat | Ne olur |
|---|---|
| 08:30 | Araç Gebze'den girer. Cihazın bağlantısı kopuktur, bilgi ulaşmaz. |
| 08:44 | Araç İzmit'ten çıkar. Çıkış deftere `PENDING` olarak yazılır. |
| 09:00 | Giriş bilgisi ulaşır: `event_time` 08:30, `received_at` 09:00. |
| Sonraki çalışma | 08:30 giriş ve 08:44 çıkış eşleşir, yolculuk yazılır. |

**Bilinen sınır:** Aynı aracın iki ayrı yolculuğundan birden fazla olay aynı anda geç kalırsa yanlış eşleşme olabilir. Bekleme süresi bu riski azaltır, sıfırlamaz.

## 7. Üreteç

10 saniyede bir çalışır (ayarlar `application.yaml`'da, `simulation` altında) ve iki iş yapar: zamanı gelen olayları deftere gönderir, yeni yolculuk planlar.

| Seçim | Nasıl |
|---|---|
| Araç sayısı | Her çalışmada 0–3 arası |
| Giriş anı | Sonraki çalışmaya kadarki rastgele bir an |
| Araç sınıfı | Ağırlıklı rastgele, çoğunluk otomobil |
| Plaka | `34ABC123` biçiminde; yolculuğu bitmemiş plaka seçilmez |
| Giriş ve çıkış | Aynı otoyolun iki farklı gişesinden, aktif şeritler |
| Yolculuk süresi | 10–20 dakika |
| Geç bilgi | Araçların yaklaşık %10'unda giriş bilgisi çıkıştan 1–10 dakika sonra gönderilir |

Plan `simulated_trips` tablosunda durur: araç, iki şerit, iki olay saati, girişin gönderileceği saat ve hangilerinin gönderildiği. Uygulama yeniden başlarsa kaldığı yerden devam eder. Gerçek bir gişe aracın ne zaman çıkacağını bilemez, bu yüzden plan olay defterine karışmaz.

Üreteç tabloya doğrudan yazmaz, `passage` paketindeki Service'i çağırır. Oranlar ve süreler `SimulationProperties` ile ayardan okunur. Testlerde üreteç kapalıdır.

- **Olayı yazmak ve "gönderildi" işaretlemek tek transaction'dadır.** Uygulama arada kapanırsa ikisi de geri alınır, olay sonraki açılışta aynı kimlikle gönderilir.
- **Uygulama kapalıyken zamanı gelen olaylar** açılışta gerçek saatleriyle gönderilir.
- **Araç yoldayken çıkış şeridi pasife çekilirse** plan değişmez, araç o şeritten çıkar. Yeni yolculuklarda şerit seçilmez.

## 8. Uç noktalar

| Metot | Yol | Rol | Başarılı | Özel hatalar |
|---|---|---|---|---|
| GET | `/api/highways/{highwayId}/plazas` | giriş yapmış herkes | 200, aktif gişeler | 404 |
| POST | `/api/highways/{highwayId}/plazas` | ADMIN | 201 | 404, 409: aynı kod, pasif otoyol, kapalı sistem değil |
| GET | `/api/plazas/{id}` | giriş yapmış herkes | 200 | 404 |
| PUT | `/api/plazas/{id}` | ADMIN | 200 | 404, 409: aynı kod |
| DELETE | `/api/plazas/{id}` | ADMIN | 204, pasife çeker | 404, 409: aktif şeridi var |
| GET | `/api/plazas/{plazaId}/lanes` | giriş yapmış herkes | 200, aktif şeritler | 404 |
| POST | `/api/plazas/{plazaId}/lanes` | ADMIN | 201 | 404, 409: aynı numara, pasif gişe veya otoyol |
| GET | `/api/lanes/{id}` | giriş yapmış herkes | 200 | 404 |
| DELETE | `/api/lanes/{id}` | ADMIN | 204, pasife çeker | 404 |
| GET | `/api/tariffs` | giriş yapmış herkes | 200 | |
| POST | `/api/tariffs` | ADMIN | 201 | 404, 409: aynı tarife, farklı otoyol, aynı gişe, pasif gişe veya otoyol |
| PUT | `/api/tariffs/{id}` | ADMIN | 200, yalnızca tutar | 404 |
| GET | `/api/passages` | OPERATOR, ADMIN | 200, sayfalı | |
| GET | `/api/passages/{id}` | OPERATOR, ADMIN | 200 | 404 |
| GET | `/api/passages/mine` | giriş yapmış herkes | 200, kendi plakası | |
| GET | `/api/passage-events?status=` | OPERATOR, ADMIN | 200, sayfalı | |

Giriş ve çıkış için POST uç noktası yoktur, olayları üreteç yazar.

**Hata kodları:** İsteğin kendisi bozuksa **400**, adı geçen kayıt yoksa **404**, istek düzgün ama mevcut durumla çelişiyorsa **409**. Token yoksa 401, rol yetmiyorsa 403.

**Güvenlikte iki tuzak:**

1. `SecurityConfig`'in sonunda `anyRequest().authenticated()` var. Rol kuralı yazılmayan her POST, PUT ve DELETE giriş yapmış herkese açık kalır. Mevcut `/api/highways` kuralı `/api/highways/{id}/plazas` yolunu **kapsamaz**.
2. `/api/passages/mine` kuralı `/api/passages/*` kuralından önce yazılır, çünkü ilk eşleşen kazanır.

## 9. Para ve zaman

- **Para `BigDecimal`:** `double` ile `0.1 + 0.2` tam `0.3` etmez. İki ondalıktan fazlası yuvarlanmaz, 400 ile reddedilir.
- **Zaman `Instant`:** Saat diliminden bağımsız tek bir anı gösterir. Veritabanında `TIMESTAMPTZ`.

## 10. Yapım sırası

Her adımın iç sırası aynıdır: **migration → entity → repository → service → controller → güvenlik → test.** Testler yeşil olmadan sonraki adıma geçilmez.

| # | Adım | Migration | Bitti sayılması için |
|---|---|---|---|
| 1 | Gişe | `V7__create_plazas.sql` | ADMIN ekler (201), USER ekleyemez (403), aynı kod 409 |
| 2 | Şerit | `V8__create_lanes.sql` | Aynı numara 409, aktif şeridi olan gişe kapanmaz |
| 3 | Tarife araştırması ve tarife | `V9__create_tariffs.sql` | Farklı otoyolların gişeleri 409, üç ondalıklı tutar 400 |
| 4 | Örnek veri | `V10__insert_demo_plaza_network.sql` | O-4 için gişeler listeleniyor |
| 5 | Olay defteri | `V11__create_passage_events.sql` | Olay doğru ayın parçasına düşüyor, aynı olay iki kez yazılmıyor |
| 6 | Eşleştirici ve geçiş | `V12__create_passages.sql` (`passage_id` sütununu da ekler) | Normal ve geç gelen giriş doğru eşleşiyor, ücret tarifeyle aynı |
| 7 | Üreteç | `V13__create_simulated_trips.sql` | Uygulama açıkken geçişler kendiliğinden oluşuyor |

Test verileri `T-` ile başlar (V6'daki kural). Testcontainers için Docker açık olmalıdır.
