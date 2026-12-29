# JWT Demo – Violation API

Spring Boot 4 + Spring Security 7 ile JWT korumalı, rol tabanlı örnek API. Veritabanı Docker'da çalışan PostgreSQL 17; şema Flyway ile yönetilir.

## Çalıştırma

> Gerekenler: Java 25 (`JAVA_HOME` bir JDK 25'i göstermeli) ve Docker Desktop.

**1. Veritabanını başlat** (proje klasöründe):

```bash
docker compose up -d
```

**2. Uygulamayı çalıştır:** IntelliJ'den `JwtDemoApplication` ya da:

```bash
./mvnw spring-boot:run
```

İlk açılışta Flyway tabloları ve demo verileri kurar. Sonraki açılışlarda logda `Schema "public" is up to date` görünür, hiçbir şey tekrar çalışmaz.

## Veritabanı (PostgreSQL + Docker volume)

| Ne | Değer |
|---|---|
| Host / port | `localhost:5433` (container içinde 5432; makinede kurulu bir PostgreSQL 5432'yi kullanıyorsa çakışmasın diye) |
| DB / kullanıcı / parola | `jwtdemo` / `jwtdemo` / `jwtdemo` (demo değerleri) |
| Veri nerede? | `pgdata` adlı named Docker volume (`docker volume ls` → `jwt-demo_pgdata`) |

Bağlantı bilgileri ortam değişkeniyle değiştirilebilir: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`.

| Komut | Ne olur? |
|---|---|
| `docker compose up -d` | DB'yi başlatır |
| `docker compose down` | Container'ı siler, **veri kalır** (volume duruyor) |
| `docker compose down -v` | Container'ı **ve volume'u** siler; sonraki açılışta Flyway her şeyi baştan kurar |
| `docker exec -it violation-db psql -U jwtdemo` | DB'ye SQL konsoluyla bağlanır |

### Şema değişiklikleri (Flyway)

Tablolar `src/main/resources/db/migration` altındaki dosyalarla kurulur:

- `V1__create_tables.sql`: tablolar
- `V2__insert_demo_data.sql`: demo kullanıcılar ve ihlaller
- `V3__normalize_plates.sql`: mevcut plakaları uygulamanın kuralına getirir (boşluksuz, büyük harf)
- `V4__create_revoked_tokens.sql`: logout ile iptal edilen token'ların kara listesi
- `V5__create_highways.sql`: otoyollar tablosu (kod benzersiz, `toll_type` yalnızca `CLOSED` / `FIXED_POINT`)
- `V6__insert_demo_highways.sql`: demo otoyollar (O-1, O-4, O-5, O-7 aktif; O-99 pasif)
- `V7__create_plazas.sql`: gişeler tablosu (her gişe bir otoyola bağlı, kod otoyol içinde benzersiz)
- `V8__create_lanes.sql`: şeritler tablosu (her şerit bir gişeye bağlı, numara 0'dan büyük ve gişe içinde benzersiz, `lane_type` yalnızca `ENTRY` / `EXIT`)
- `V9__create_tariffs.sql`: tarifeler tablosu (giriş gişesi + çıkış gişesi + araç sınıfı benzersiz, iki gişe farklı, tutar 0 veya üstü)
- `V10__insert_demo_plaza_network.sql`: O-4 için örnek gişe ağı (Gebze ve Doğu İzmit; her gişede 2 giriş + 2 çıkış şeridi; 2 yön × 6 sınıf = 12 tarife)
- `V11__create_passage_events.sql`: olay defteri. `event_time`'a göre aylık parçalara bölünür (Aralık 2026 – Aralık 2027, sınırlar UTC); parçası olmayan ayın olayı `passage_events_default`'a düşer
- `V12__create_passages.sql`: geçişler (tamamlanan yolculuklar) tablosu ve olay defterine, olayın hangi geçişe ait olduğunu gösteren `passage_id` sütunu
- `V13__create_simulated_trips.sql`: üretecin planladığı yolculuklar (araç, iki şerit, saatler, olay kimlikleri, neyin gönderildiği); bir plakanın aynı anda en fazla bir bitmemiş yolculuğu olur

Flyway hangi dosyaların çalıştığını DB'deki `flyway_schema_history` tablosunda tutar ve her açılışta sadece **yeni** dosyaları çalıştırır.

**Kural:** Çalışmış bir migration dosyası değiştirilmez (Flyway checksum'ı tutar, değişirse uygulama açılmaz). Değişiklik için yeni dosya yazılır, ör. `V5__add_email_to_users.sql`. Hibernate `ddl-auto: validate` ile çalışır: entity'ler tablolarla uyuşmazsa uygulama açılışta hata verir.

## Testler

```bash
./mvnw test
```

Sadece **Docker'ın çalışıyor olması** yeterli. `docker compose up` gerekmez. Testler Testcontainers ile kendi geçici PostgreSQL container'larını açar, Flyway migration'larını uygular ve iş bitince container'ı siler. Compose'daki veritabanına (5433) dokunmazlar.

- `SecurityIntegrationTests`: gerçek login → gerçek JWT → gerçek veritabanı. Rol matrisini, sahipliği (USER başkasının kaydına 403 alır), pasif hesabı, süresi dolmuş token'ı, yanlış issuer'ı, plaka normalizasyonunu ve hata formatını test eder.
- `LogoutIntegrationTests`: logout → 204, iptal edilmiş token → 401, tekrar login olunca yeni token çalışır, diğer kullanıcılar ve aynı kullanıcının başka token'ları etkilenmez, süresi dolmuş kayıtlar temizlenir.
- `HighwayIntegrationTests`: otoyol uç noktaları. ADMIN ekler (201 + `Location`), OPERATOR/USER yazamaz (403), aynı kod ikinci kez eklenemez (409), eksik alan 400, olmayan id 404, kod güncelleme, DELETE'in kaydı silmeyip pasife çekmesi.
- `PlazaIntegrationTests`: gişe uç noktaları. ADMIN ekler (201), OPERATOR/USER ekleyemez (403), aynı kod, pasif otoyol ve kapalı sistem olmayan otoyol 409, boş kod 400, olmayan otoyol 404, kod güncelleme, DELETE'in pasife çekmesi.
- `LaneIntegrationTests`: şerit uç noktaları. ADMIN ekler (201 + `Location`), OPERATOR/USER yazamaz (403), okuma giriş ister (401), aynı numara aynı gişede 409 ama başka gişede serbest, geçersiz numara/tip 400, olmayan gişe ya da şerit 404, pasif gişe ya da otoyol 409, aktif şeridi olan gişe kapanmaz (409), DELETE'in pasife çekmesi.
- `TariffIntegrationTests`: tarife uç noktaları. ADMIN ekler (201 + `Location`) ve tutarı günceller (200), OPERATOR/USER yazamaz (403), okuma giriş ister (401), ters yön ayrı tarife olarak eklenir, negatif ya da üç ondalıklı tutar 400, olmayan gişe ya da tarife 404, aynı tarife, aynı gişe, farklı otoyollar, pasif gişe ya da otoyol 409.
- `DemoNetworkIntegrationTests`: V10'daki örnek ağ. O-4'ün iki gişesi, şeritleri ve iki yöndeki 12 tarifesi doğru listeleniyor.
- `PassageEventIntegrationTests`: olay defteri. Olay kendi ayının parçasına, parçası yoksa DEFAULT parçaya düşer, aynı olay iki kez yazılmaz, olmayan şerit hata verir, liste sayfalı ve duruma göre süzülür, USER göremez (403), geçersiz durum ya da sayfa bilgisi 400.
- `PassageIntegrationTests`: eşleştirici ve geçiş uç noktaları. Normal ve geç gelen giriş eşleşir, ücret tarifeden kopyalanır, yeni ulaşan çıkış bekletilir, tarife yoksa olaylar `PENDING` kalır ve loga uyarı düşer, 24 saat eşleşmeyen olay `UNMATCHED` olur, aynı yolculuk iki kez yazılmaz, USER bütün geçişleri göremez (403) ama kendininkileri görür (200). Zamanlayıcı testlerde kapalıdır (`src/test/resources/config/application.yaml`), testler eşleştiriciyi kendileri çalıştırır.
- `SimulationIntegrationTests`: üreteç. Planlanan yolculuklar aynı otoyolun iki farklı gişesi arasındadır, pasif otoyol, gişe ya da şerit seçilmez, olaylar zamanı gelince gönderilir, geç gönderilen giriş de eşleşir, yeniden gönderilen olay ikinci kez yazılmaz, yolculuğu bitmemiş plaka yeniden seçilmez. Üretecin zamanlayıcısı da testlerde kapalıdır.
- `PlateNormalizerTests`: plaka kuralı için birim testleri (Türkçe locale dahil).

GitHub'da `main`'e her push'ta ve `main`'e açılan PR'larda aynı testler otomatik olarak çalışır (`.github/workflows/ci.yml`).

## API'yi başka bir geliştirici nasıl kullanır?

| Ne | Adres |
|---|---|
| Swagger UI (oku, dene, curl al) | http://localhost:8080/swagger-ui.html |
| OpenAPI sözleşmesi (JSON) | http://localhost:8080/v3/api-docs |
| OpenAPI sözleşmesi (YAML) | http://localhost:8080/v3/api-docs.yaml |

1. Swagger UI'da **Auth → POST /auth/login** → *Try it out* → *Execute*. Dönen `accessToken`'ı kopyalayın.
2. Sağ üstteki **Authorize**'a yapıştırın (başına `Bearer` yazmadan).
3. Herhangi bir endpoint'te *Try it out* → *Execute*. Cevabın üstünde hazır **curl** komutu çıkar.

Sözleşme dosyasıyla yapılabilecekler:
- **Postman:** *Import* → `http://localhost:8080/v3/api-docs` → tüm istekler koleksiyon olarak gelir.
- **İstemci kodu üretme:** [openapi-generator](https://openapi-generator.tech) ile TypeScript, Kotlin, Java… istemcisi üretilebilir.

Swagger dokümanı koddaki anotasyonlardan üretilir; kod değişince doküman da kendiliğinden güncellenir.

## Demo kullanıcıları

| kullanıcı | parola | rol | not |
|---|---|---|---|
| admin | admin123 | ADMIN | her şey |
| operator | operator123 | OPERATOR | sadece okur |
| user | user123 | USER | sadece kendi plakası (34A0261) |
| pasif | pasif123 | USER | hesap pasif → giriş 401 |

## Endpoint'ler

| Metot | Yol | Rol |
|---|---|---|
| POST | `/auth/login` | herkes |
| POST | `/auth/logout` | token sahibi (her rol) |
| GET | `/api/public/health` | herkes |
| GET | `/api/violations` | OPERATOR, ADMIN |
| POST | `/api/violations` | ADMIN |
| DELETE | `/api/violations/{id}` | ADMIN |
| GET | `/api/violations/{id}` | OPERATOR, ADMIN; USER yalnızca kendi kaydı |
| GET | `/api/violations/mine` | USER |
| GET | `/api/admin/users` | ADMIN |
| GET | `/api/highways` | giriş yapmış herkes (yalnızca aktif otoyollar) |
| GET | `/api/highways/{id}` | giriş yapmış herkes (pasif kayıt da görülür) |
| POST | `/api/highways` | ADMIN |
| PUT | `/api/highways/{id}` | ADMIN |
| DELETE | `/api/highways/{id}` | ADMIN (kaydı silmez, `active=false` yapar; tekrar çağrılırsa yine 204) |
| GET | `/api/highways/{highwayId}/plazas` | giriş yapmış herkes (yalnızca aktif gişeler) |
| POST | `/api/highways/{highwayId}/plazas` | ADMIN (otoyol aktif ve `CLOSED` olmalı) |
| GET | `/api/plazas/{id}` | giriş yapmış herkes (pasif kayıt da görülür) |
| PUT | `/api/plazas/{id}` | ADMIN (gişenin otoyolu değişmez) |
| DELETE | `/api/plazas/{id}` | ADMIN (kaydı silmez, `active=false` yapar; aktif şeridi varsa 409) |
| GET | `/api/plazas/{plazaId}/lanes` | giriş yapmış herkes (yalnızca aktif şeritler, numara sırasıyla) |
| POST | `/api/plazas/{plazaId}/lanes` | ADMIN (gişe ve otoyolu aktif olmalı) |
| GET | `/api/lanes/{id}` | giriş yapmış herkes (pasif kayıt da görülür) |
| DELETE | `/api/lanes/{id}` | ADMIN (kaydı silmez, `active=false` yapar) |
| GET | `/api/tariffs` | giriş yapmış herkes (bütün tarifeler) |
| POST | `/api/tariffs` | ADMIN (iki gişe aynı otoyolda ve farklı olmalı; gişeler ve otoyol aktif olmalı) |
| PUT | `/api/tariffs/{id}` | ADMIN (yalnızca tutar değişir) |
| GET | `/api/passage-events?status=&page=&size=` | OPERATOR, ADMIN (sayfalı, en yeni olay üstte; `status` boşsa hepsi) |
| GET | `/api/passages?page=&size=` | OPERATOR, ADMIN (sayfalı, en son çıkan üstte) |
| GET | `/api/passages/{id}` | OPERATOR, ADMIN |
| GET | `/api/passages/mine` | giriş yapmış herkes (yalnızca kendi plakası; plakası yoksa boş liste) |

Şerit için PUT yoktur: numara ve tip (`ENTRY` / `EXIT`) sonradan değiştirilemez. Pasife çekilen şeridin numarası aynı gişede yeniden kullanılamaz. Gişeyi kapatmak için önce şeritleri pasife çekilir.

Tarifede her yön ayrı kayıttır: Gebze→İzmit ve İzmit→Gebze için iki ayrı POST gerekir. Tabloda yalnızca güncel fiyat durur, geçmiş saklanmaz. Tutarda ikiden fazla ondalık yuvarlanmaz, 400 ile reddedilir. Gişesi sonradan pasife çekilen tarife listede kalır ve tutarı güncellenebilir.

Olay defterine yazan bir uç nokta yoktur: olayları üreteç, uygulamanın içinden `PassageEventService.save` ile gönderir. Aynı olay (aynı `event_uuid` ve `event_time`) tekrar gelirse hata vermeden yok sayılır. Durum `PENDING`, `MATCHED` ya da `UNMATCHED` olur; sayfa 0'dan başlar, `size` varsayılan 20, en fazla 100'dür.

Geçişleri de istemci yazmaz. Eşleştirici (`PassageMatcher`) bekleyen olayları plakaya göre gruplar, olay saatine göre sıralar ve art arda gelen giriş ile çıkışı bir geçiş yapar. Ayarları `application.yaml`'da `passage.matcher` altındadır:

| Ayar | Değer | Anlamı |
|---|---|---|
| `enabled` | `true` | `false` olursa eşleştirici kendiliğinden çalışmaz |
| `interval` | `2m` | Bir çalışma bittikten bu kadar sonra yeniden çalışır |
| `wait-after-exit` | `5m` | Çıkış sunucuya ulaştıktan sonra beklenen süre. Geçiş, çıkıştan yaklaşık 5–7 dakika sonra listede görünür |
| `expire-after` | `24h` | Ulaştıktan bu kadar sonra hâlâ eşleşmeyen olay `UNMATCHED` olur |

Tarifesi olmayan gişe çiftinde geçiş oluşmaz: olaylar `PENDING` kalır ve her çalışmada loga uyarı düşer. Fiyat süre dolmadan girilirse geçiş sonraki çalışmada oluşur.

Uygulama açıkken araçları üreteç (`TripGenerator`) yola çıkarır: yolculuğu `simulated_trips` tablosuna planlar, giriş ve çıkış olaylarını zamanı gelince olay defterine gönderir. Plan veritabanında durduğu için uygulama yeniden başlayınca kaldığı yerden devam eder. İlk geçiş, uygulama açıldıktan yaklaşık 15–30 dakika sonra listede görünür (yolculuk 10–20 dk + eşleştiricinin beklemesi 5–7 dk). Ayarları `application.yaml`'da `simulation` altındadır:

| Ayar | Değer | Anlamı |
|---|---|---|
| `enabled` | `true` | `false` olursa araç üretilmez ve planlanmış olaylar gönderilmez |
| `interval` | `10s` | Bir çalışma bittikten bu kadar sonra yeniden çalışır |
| `max-vehicles-per-run` | `3` | Her çalışmada 0 ile bu sayı arasında araç yola çıkar |
| `travel-time-min` / `-max` | `10m` / `20m` | Yolculuk süresi, araç başına rastgele |
| `late-entry-ratio` | `0.1` | Araçların bu oranında giriş bilgisi çıkıştan sonra gönderilir |
| `late-entry-delay-min` / `-max` | `1m` / `10m` | Geç giriş bilgisinin çıkıştan ne kadar sonra gönderileceği |
| `vehicle-class-weights` | `75, 10, 4, 4, 3, 4` | 1.–6. sınıfın ağırlığı; büyük olan daha sık çıkar |

Hatalar tek formatta döner (`ErrorResponse`): **400** eksik/hatalı alan (`errors` alanında ayrıntı), **401** token yok/geçersiz/süresi dolmuş/iptal edilmiş, **403** rol yetersiz ya da kayıt size ait değil, **404** kayıt yok (otoyol, gişe, şerit, tarife, geçiş), **409** istek mevcut durumla çelişiyor: otoyol ya da gişe kodu (`errors.code`) veya şerit numarası (`errors.laneNo`) başka bir kayıtta kullanılıyor, otoyol gişe eklemeye uygun değil, gişe ya da otoyolu pasif olduğu için şerit eklenemiyor, gişenin aktif şeridi var, aynı tarife zaten var, tarifenin gişeleri uygun değil (`message`).

Not: Violation uç noktaları 404'ü gövdesiz döner (API'nin ilk sürümündeki davranış korundu); Highway, Plaza, Lane, Tariff ve Passage'da 404 de `ErrorResponse` formatındadır.

## Kod yapısı (katmanlar)

Her alan (`violation`, `highway`, `highway.plaza`, `tariff`, `passage`) aynı katmanlarla yazılır; `simulation` paketinin uç noktası olmadığı için Controller'ı ve DTO'su yoktur. Gişe ve şerit birlikte `highway.plaza` paketindedir; `highway` paketi onları tanımaz. `tariff` paketi `highway.plaza`'yı, `passage` paketi ikisini de, `simulation` paketi hepsini tanır; tersi olmaz. Plaka yazım kuralı (`PlateNormalizer`) `violation` ve `passage` için ortaktır, bu yüzden ayrı `plate` paketindedir. Giriş yapan kullanıcının plakasını ikisi de `UserService.plateOf` ile bulur. İstek yukarıdan aşağı akar, her katmanın tek bir sorumluluğu vardır:

| Katman | Örnek | Sorumluluğu |
|---|---|---|
| Controller | `HighwayController` | HTTP'yi karşılar: URL, metot, `@Valid` ile istek doğrulama, durum kodu (201, 204...). İş kuralı içermez. |
| DTO (istek) | `HighwayRequestDto` | İstemcinin gönderebileceği alanlar ve doğrulama kuralları. `id`, `active`, `createdAt` gibi sunucunun alanları burada yoktur. |
| Service | `HighwayService` | İş kuralları (kod benzersiz mi, kayıt var mı) ve `@Transactional` sınırı. Entity'yi DTO'ya burada çevirir. |
| Repository | `HighwayRepository` | Veritabanı erişimi (Spring Data JPA, `existsByCode` gibi türetilmiş sorgular). |
| Entity | `Highway` | Tablonun Java karşılığı. Yalnızca veri taşır, kurallar Service'tedir. `id` alanının setter'ı yoktur. |
| DTO (cevap) | `HighwayResponseDto` | API'nin dışarı verdiği sözleşme. Entity değişse de bu ancak bilinçli olarak değişir. |

Kural: **Entity service'in dışına çıkmaz.** Controller yalnızca DTO görür. Böylece tablo yapısı değişince API sözleşmesi kendiliğinden bozulmaz ve istemci, sunucunun belirlemesi gereken alanları (ör. `active`) gönderemez.

Katmanlar dışındaki ortak parçalar `config` paketindedir: `SecurityConfig` (URL rol kuralları), `ApiExceptionHandler` (controller'da oluşan hatalar → `ErrorResponse`), `SecurityErrorResponses` (filtrelerde oluşan 401/403 → `ErrorResponse`).

### Logout nasıl çalışır?

JWT stateless'tır: sunucu verdiği token'ı hatırlamaz, süresi dolana kadar kabul eder. Logout'u gerçek kılmak için:

1. `POST /auth/logout` token'ın `jti` (benzersiz kimlik) değerini PostgreSQL'deki `revoked_tokens` tablosuna yazar (`V4__create_revoked_tokens.sql`). Cevap **204** olur.
2. Her istekte `JwtDecoder` imza, süre ve issuer kontrolünden sonra `RevokedTokenValidator`'ı da çalıştırır. Kara listedeki token **401 "Token iptal edilmiş"** alır.
3. Liste veritabanında tutulduğu için uygulama yeniden başlasa da iptaller geçerli kalır.
4. Her logout'ta süresi dolmuş kayıtlar silinir. Süresi dolan token zaten reddedildiği için onu listede tutmaya gerek yoktur, tablo da büyümez.

Logout **sadece gönderilen token'ı** iptal eder. Kullanıcının başka cihazlardaki token'ları ve diğer kullanıcılar etkilenmez.

## Elle test

- İstekleri denemek için Swagger UI kullanılır (yukarıdaki "API'yi başka bir geliştirici nasıl kullanır?" bölümü).
- Veriyi görmek: `docker exec -it violation-db psql -U jwtdemo -c "SELECT * FROM violations;"` (otoyollar için `highways`, gişeler için `plazas`, şeritler için `lanes`, tarifeler için `tariffs`, olay defteri için `passage_events`, geçişler için `passages`, planlanan yolculuklar için `simulated_trips`)

## Demo sınırları

Bu proje bir öğrenme demosu. Aşağıdakiler bilinçli olarak kapsam dışında bırakıldı. Gerçek bir projede her biri ele alınmalı.

**Gizli bilgiler ve ortam ayarları**
- JWT secret ve DB parolası `application.yaml` / `docker-compose.yml` içinde düz yazılı. Gerçekte ortam değişkeninden ya da bir secret yöneticisinden (Vault vb.) okunur. Uygulama açılırken sadece secret'ın en az 32 byte olup olmadığı kontrol ediliyor.
- Swagger UI ve `/v3/api-docs` herkese açık. `show-sql: true` sabit. 401 cevabında token hatasının ayrıntısı veriliyor. Bunların hepsi bir `prod` profiliyle kapatılmalı.

**Token yaşam döngüsü**
- **Logout sadece o token'ı iptal eder.** "Tüm cihazlardan çıkış" yok.
- Token, rolleri ve hesabın aktif olup olmadığını üretildiği andaki haliyle taşır. Admin bir kullanıcının rolünü alsa ya da hesabını pasifleştirse bile o kullanıcının elindeki token süresi dolana kadar (15 dk) çalışmaya devam eder. Logout bunu çözmez. Çözüm için kullanıcı bazında bir `token_version` gerekir.
- Kara liste kontrolü her istekte bir veritabanı sorgusu yapar (primary key üzerinden, hızlı). Çok yüksek trafikte bunun yerine Redis gibi bir önbellek tercih edilir.
- Refresh token yok. Süre dolunca kullanıcı tekrar login olur.

**Kötüye kullanım koruması**
- Login'de hız sınırı ya da hesap kilitleme yok, yani brute-force denemelerine açık. Demo parolaları (`admin123` vb.) bilerek basit tutuldu.

**Ölçeklenme**
- Olay defteri ve geçişler dışındaki liste endpoint'lerinde sayfalama yok. `GET /api/violations`, `GET /api/highways` ve `GET /api/tariffs` bütün tabloyu, `GET /api/passages/mine` kullanıcının bütün geçişlerini döner.
- Olay defterinin ay parçaları Aralık 2027'de biter. Sonraki aylar için parçalar o tarihten önce yeni bir migration ile açılmalı; açılmazsa olaylar kaybolmaz ama DEFAULT parçada birikir.
- Üreteç açık kaldıkça tablolar büyür: günde yaklaşık 13.000 yolculuk, yani 26.000 olay. Eski kayıtları silen bir iş yok.
- `GET /api/admin/users` her kullanıcının rolleri için ayrı bir sorgu çalıştırıyor (N+1). Az kullanıcıyla sorun değil, ama gerçek veride tek bir join sorgusu gerekir.
