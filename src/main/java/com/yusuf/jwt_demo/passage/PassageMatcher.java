package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.highway.plaza.Lane;
import com.yusuf.jwt_demo.highway.plaza.LaneType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

// Eşleştirici: bekleyen olaylardan yolculukları bulur.
// Olaylar geliş sırasına göre değil gerçekleştikleri saate göre dizilir; geç gelen giriş bu sayede yerini bulur.
// Ne zaman çalışacağını PassageMatcherScheduler belirler.
@Slf4j
@Component
@RequiredArgsConstructor
public class PassageMatcher {

    private final PassageEventRepository eventRepo;
    private final PassageEventService eventService;
    private final PassageService passageService;
    private final PassageMatcherProperties properties;

    // Burada @Transactional yok: her geçiş kendi transaction'ında yazılır, birinin hatası diğerlerini geri almaz.
    public void run() {
        Instant now = Instant.now();
        Instant exitReceivedBefore = now.minus(properties.waitAfterExit());
        for (List<PassageEvent> events : pendingEventsByPlate()) {
            matchPlate(events, exitReceivedBefore);
        }

        // Eşleştirmeden sonra: süresi dolmak üzere olan olay son bir kez denenmiş olur
        int expired = eventService.markUnmatched(now.minus(properties.expireAfter()));
        if (expired > 0) {
            log.info("{} olay süresi içinde eşleşmedi, UNMATCHED yapıldı", expired);
        }
    }

    // Her listede tek plakanın olayları var, saat sırasıyla (sıralamayı sorgu yapar, gruplama bozmaz)
    private Collection<List<PassageEvent>> pendingEventsByPlate() {
        return eventRepo.findForMatching(PassageEventStatus.PENDING).stream()
                .collect(Collectors.groupingBy(PassageEvent::getPlate))
                .values();
    }

    // Art arda gelen her iki olaya bakar
    private void matchPlate(List<PassageEvent> events, Instant exitReceivedBefore) {
        for (int i = 0; i + 1 < events.size(); i++) {
            PassageEvent entry = events.get(i);
            PassageEvent exit = events.get(i + 1);
            // Yeni ulaşan çıkış biraz bekler: araya girecek geç bir olay yolda olabilir
            if (isJourney(entry, exit) && !exit.getReceivedAt().isAfter(exitReceivedBefore)) {
                createPassage(entry, exit);
            }
        }
    }

    private static boolean isJourney(PassageEvent entry, PassageEvent exit) {
        return entry.getLane().getLaneType() == LaneType.ENTRY
                && exit.getLane().getLaneType() == LaneType.EXIT
                && highwayId(entry.getLane()).equals(highwayId(exit.getLane()))
                && exit.getEventTime().isAfter(entry.getEventTime());
    }

    private static Long highwayId(Lane lane) {
        return lane.getPlaza().getHighway().getId();
    }

    // Tek bir yolculuğun hatası, sıradaki araçların eşleşmesini durdurmasın
    private void createPassage(PassageEvent entry, PassageEvent exit) {
        try {
            passageService.create(entry, exit);
        } catch (RuntimeException e) {
            log.error("Geçiş yazılamadı: giriş olayı={}, çıkış olayı={}", entry.getId(), exit.getId(), e);
        }
    }
}
