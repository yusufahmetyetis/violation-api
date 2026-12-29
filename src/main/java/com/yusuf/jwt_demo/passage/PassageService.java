package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.highway.plaza.Plaza;
import com.yusuf.jwt_demo.plate.PlateNormalizer;
import com.yusuf.jwt_demo.tariff.TariffService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

// Geçişleri yazar ve listeler. Hangi girişin hangi çıkışla eşleştiğine PassageMatcher karar verir.
@Slf4j
@Service
@RequiredArgsConstructor
public class PassageService {

    private final PassageRepository passageRepo;
    private final PassageEventRepository eventRepo;
    private final TariffService tariffService;

    // Geçişi yazmak ve iki olayı MATCHED yapmak tek transaction'dadır: ya hepsi olur ya hiçbiri.
    @Transactional
    public void create(PassageEvent entry, PassageEvent exit) {
        Plaza entryPlaza = entry.getLane().getPlaza();
        Plaza exitPlaza = exit.getLane().getPlaza();
        Optional<BigDecimal> amount = tariffService.findAmount(
                entryPlaza.getId(), exitPlaza.getId(), entry.getVehicleClass());
        if (amount.isEmpty()) {
            // Olaylar PENDING kalır; fiyat girilirse geçiş sonraki çalışmada oluşur
            log.warn("Tarife yok, geçiş yazılmadı: plaka={}, giriş gişesi={}, çıkış gişesi={}, sınıf={}",
                    entry.getPlate(), entryPlaza.getCode(), exitPlaza.getCode(), entry.getVehicleClass());
            return;
        }

        Passage passage = new Passage();
        passage.setPlate(entry.getPlate());
        passage.setVehicleClass(entry.getVehicleClass());
        passage.setEntryLane(entry.getLane());
        passage.setEntryTime(entry.getEventTime());
        passage.setExitLane(exit.getLane());
        passage.setExitTime(exit.getEventTime());
        passage.setAmount(amount.get());
        passage.setCreatedAt(Instant.now());
        passageRepo.save(passage);

        // İki olay da hâlâ PENDING değilse başkası bizden önce eşleştirmiştir.
        // Hata, yukarıda yazılan geçişi de geri alır; aynı yolculuk ikinci kez yazılmaz.
        int matched = eventRepo.markMatched(passage, List.of(entry.getId(), exit.getId()));
        if (matched != 2) {
            throw new IllegalStateException("Olaylar artık PENDING değil: " + entry.getId() + ", " + exit.getId());
        }
    }

    @Transactional(readOnly = true)
    public Page<PassageResponseDto> list(Pageable pageable) {
        return passageRepo.findAllByOrderByExitTimeDescIdDesc(pageable).map(PassageResponseDto::from);
    }

    @Transactional(readOnly = true)
    public PassageResponseDto getById(Long id) {
        return passageRepo.findById(id).map(PassageResponseDto::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Geçiş bulunamadı"));
    }

    @Transactional(readOnly = true)
    public List<PassageResponseDto> listByPlate(String plate) {
        if (plate == null) {
            return List.of();   // kullanıcının kayıtlı plakası yok
        }
        return passageRepo.findByPlateOrderByExitTimeDescIdDesc(PlateNormalizer.normalize(plate)).stream()
                .map(PassageResponseDto::from).toList();
    }
}
