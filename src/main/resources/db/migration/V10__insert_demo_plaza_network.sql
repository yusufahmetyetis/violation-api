-- Flyway migration V10: O-4 için örnek gişe ağı. Bilgiler örnek amaçlıdır, resmi kayıt değildir.
-- Kayıtlar sabit id ile değil koduyla bulunur: id'yi veritabanı verir, her ortamda farklı olabilir.
-- active yazılmadığı için hepsi DEFAULT TRUE ile aktif başlar.

-- Gişeler
INSERT INTO plazas (highway_id, code, name, created_at)
SELECT h.id, p.code, p.name, NOW()
FROM highways h
         CROSS JOIN (VALUES ('GEBZE', 'Gebze Gişeleri'),
                            ('DOGU-IZMIT', 'Doğu İzmit Gişeleri')) AS p (code, name)
WHERE h.code = 'O-4';

-- Şeritler: her gişede 2 giriş (1, 2) ve 2 çıkış (3, 4)
INSERT INTO lanes (plaza_id, lane_no, lane_type, created_at)
SELECT p.id, l.lane_no, l.lane_type, NOW()
FROM plazas p
         JOIN highways h ON h.id = p.highway_id
         CROSS JOIN (VALUES (1, 'ENTRY'),
                            (2, 'ENTRY'),
                            (3, 'EXIT'),
                            (4, 'EXIT')) AS l (lane_no, lane_type)
WHERE h.code = 'O-4'
  AND p.code IN ('GEBZE', 'DOGU-IZMIT');

-- Tarifeler: 2 yön x 6 sınıf = 12 satır, iki yönün fiyatı aynı.
-- Fiyatlar KGM'nin 2026 O-4 tablosundan (docs/toll-passage-design.md, bölüm 2).
INSERT INTO tariffs (entry_plaza_id, exit_plaza_id, vehicle_class, amount, created_at)
SELECT entry_plaza.id, exit_plaza.id, t.vehicle_class, t.amount, NOW()
FROM highways h
         CROSS JOIN (VALUES ('GEBZE', 'DOGU-IZMIT'),
                            ('DOGU-IZMIT', 'GEBZE')) AS r (entry_code, exit_code)
         JOIN plazas entry_plaza ON entry_plaza.highway_id = h.id AND entry_plaza.code = r.entry_code
         JOIN plazas exit_plaza ON exit_plaza.highway_id = h.id AND exit_plaza.code = r.exit_code
         CROSS JOIN (VALUES ('CLASS_1', 49.00),
                            ('CLASS_2', 56.00),
                            ('CLASS_3', 102.00),
                            ('CLASS_4', 148.00),
                            ('CLASS_5', 168.00),
                            ('CLASS_6', 20.00)) AS t (vehicle_class, amount)
WHERE h.code = 'O-4';
