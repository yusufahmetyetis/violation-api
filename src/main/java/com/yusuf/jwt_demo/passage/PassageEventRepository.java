package com.yusuf.jwt_demo.passage;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.UUID;

public interface PassageEventRepository extends JpaRepository<PassageEvent, Long> {

    // Olayı yazar; aynı olay zaten varsa hiçbir şey yapmaz. Dönen değer yazılan satır sayısı: 1 ya da 0.
    // save() yerine SQL: "önce bak, sonra yaz" iki istek aynı anda gelirse kopyayı kaçırır ve hata verir.
    // ON CONFLICT ile kontrol ve yazma tek adımdır. status yazılmaz, tablo PENDING verir.
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO passage_events (event_uuid, plate, vehicle_class, lane_id, event_time, received_at)
            VALUES (:eventUuid, :plate, :vehicleClass, :laneId, :eventTime, :receivedAt)
            ON CONFLICT (event_uuid, event_time) DO NOTHING
            """)
    int insertIfAbsent(UUID eventUuid, String plate, String vehicleClass, Long laneId,
                       Instant eventTime, Instant receivedAt);

    // GET listesi: en yeni olay üstte. Saati aynı olanlarda id sırası, sayfalar arasında kayma olmasını önler.
    Page<PassageEvent> findAllByOrderByEventTimeDescIdDesc(Pageable pageable);

    Page<PassageEvent> findByStatusOrderByEventTimeDescIdDesc(PassageEventStatus status, Pageable pageable);
}
