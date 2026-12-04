-- Flyway migration V6: demo otoyolları. Bilgiler örnek amaçlıdır, resmi kayıt değildir.
-- active yazılmayan satırlarda V5'teki DEFAULT TRUE devreye girer.
-- Testler bu kodları KULLANMAZ (O-1, O-4, O-5, O-7, O-99); test verileri 'T-' ile başlar.

INSERT INTO highways (code, name, operator, toll_type, created_at)
VALUES ('O-1', 'İstanbul Çevre Yolu (15 Temmuz Şehitler Köprüsü)', 'KGM', 'FIXED_POINT', NOW()),
       ('O-4', 'Anadolu Otoyolu (İstanbul–Ankara)', 'KGM', 'CLOSED', NOW()),
       ('O-5', 'İstanbul–İzmir Otoyolu', 'Otoyol A.Ş.', 'CLOSED', NOW()),
       ('O-7', 'Kuzey Marmara Otoyolu', 'ICA', 'CLOSED', NOW());

-- Pasif örnek: GET listesinde görünmemeli, GET /{id} ile görülebilir
INSERT INTO highways (code, name, operator, toll_type, active, created_at)
VALUES ('O-99', 'Demo Hizmet Dışı Otoyol', 'KGM', 'CLOSED', FALSE, NOW());