package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.plate.PlateNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

// Olay defterinin kuralları burada. Yalnızca olayı kaydeder; girişle çıkışı eşleştirmek ayrı bir iştir.
@Service
@RequiredArgsConstructor
public class PassageEventService {

    private final PassageEventRepository eventRepo;

    // true: yazıldı, false: aynı olay zaten defterdeydi. Cihaz aynı olayı tekrar gönderebilir, bu bir hata değildir.
    @Transactional
    public boolean save(PassageEventRequestDto req) {
        int inserted = eventRepo.insertIfAbsent(
                req.eventUuid(),
                PlateNormalizer.normalize(req.plate()),   // eşleştirme plakayı birebir karşılaştırır
                req.vehicleClass().name(),
                req.laneId(),
                req.eventTime(),
                Instant.now());                           // ulaşma anını gönderen değil sunucu belirler
        return inserted == 1;
    }

    // Bu andan önce ulaşmış ve hâlâ bekleyen olaylardan vazgeçer. Dönen değer olay sayısı.
    // Süre olay saatinden değil ulaşma anından sayılır: çok geç ulaşan olay da eşleşmek için tam süresini alır.
    @Transactional
    public int markUnmatched(Instant receivedBefore) {
        return eventRepo.markUnmatched(receivedBefore);
    }

    // status null ise bütün olaylar
    @Transactional(readOnly = true)
    public Page<PassageEventResponseDto> list(PassageEventStatus status, Pageable pageable) {
        Page<PassageEvent> events = status == null
                ? eventRepo.findAllByOrderByEventTimeDescIdDesc(pageable)
                : eventRepo.findByStatusOrderByEventTimeDescIdDesc(status, pageable);
        return events.map(PassageEventResponseDto::from);
    }
}
