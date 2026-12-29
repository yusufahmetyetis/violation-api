package com.yusuf.jwt_demo.tariff;

import com.yusuf.jwt_demo.highway.plaza.Plaza;
import com.yusuf.jwt_demo.highway.plaza.PlazaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

// Tarife kuralları burada. Controller'la yalnızca DTO konuşur.
@Service
@RequiredArgsConstructor
public class TariffService {

    private final TariffRepository tariffRepo;
    private final PlazaRepository plazaRepo;

    @Transactional(readOnly = true)
    public List<TariffResponseDto> list() {
        return tariffRepo.findAllByOrderByEntryPlazaIdAscExitPlazaIdAscVehicleClassAsc().stream()
                .map(TariffResponseDto::from).toList();
    }

    @Transactional
    public TariffResponseDto create(TariffRequestDto req) {
        Plaza entry = findPlazaOrThrow(req.entryPlazaId(), "Giriş gişesi bulunamadı");
        Plaza exit = findPlazaOrThrow(req.exitPlazaId(), "Çıkış gişesi bulunamadı");
        requireValidRoute(entry, exit);
        requireActive(entry, exit);

        if (tariffRepo.existsByEntryPlazaIdAndExitPlazaIdAndVehicleClass(
                entry.getId(), exit.getId(), req.vehicleClass())) {
            throw new DuplicateTariffException();
        }

        Tariff tariff = new Tariff();
        tariff.setEntryPlaza(entry);
        tariff.setExitPlaza(exit);
        tariff.setVehicleClass(req.vehicleClass());
        tariff.setAmount(req.amount());
        tariff.setCreatedAt(Instant.now());   // kullanıcı değil sunucu belirler
        return TariffResponseDto.from(tariffRepo.save(tariff));
    }

    // Gişe sonradan pasife çekilmiş olsa da var olan tarifenin tutarı düzeltilebilir.
    @Transactional
    public TariffResponseDto updateAmount(Long id, TariffAmountRequestDto req) {
        Tariff tariff = findTariffOrThrow(id);
        tariff.setAmount(req.amount());
        return TariffResponseDto.from(tariff);   // save() gerekmiyor: dirty checking
    }

    // Yolculuğun ücreti. Boş dönerse bu yön ve sınıf için tarife girilmemiştir; ne yapılacağına çağıran karar verir.
    @Transactional(readOnly = true)
    public Optional<BigDecimal> findAmount(Long entryPlazaId, Long exitPlazaId, VehicleClass vehicleClass) {
        return tariffRepo.findByEntryPlazaIdAndExitPlazaIdAndVehicleClass(entryPlazaId, exitPlazaId, vehicleClass)
                .map(Tariff::getAmount);
    }

    // Kapalı sistemde araç aynı otoyolun bir gişesinden girer, başka gişesinden çıkar.
    private static void requireValidRoute(Plaza entry, Plaza exit) {
        if (entry.getId().equals(exit.getId())) {
            throw new TariffConflictException("Giriş ve çıkış gişesi aynı olamaz");
        }
        if (!entry.getHighway().getId().equals(exit.getHighway().getId())) {
            throw new TariffConflictException("Giriş ve çıkış gişesi aynı otoyolda olmalı");
        }
    }

    // requireValidRoute'tan sonra çağrılır: otoyol ortak olduğu için birine bakmak yeterli.
    private static void requireActive(Plaza entry, Plaza exit) {
        if (!entry.isActive() || !exit.isActive()) {
            throw new TariffConflictException("Pasif gişeye tarife eklenemez");
        }
        if (!entry.getHighway().isActive()) {
            throw new TariffConflictException("Pasif otoyolun gişelerine tarife eklenemez");
        }
    }

    private Plaza findPlazaOrThrow(Long id, String message) {
        return plazaRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, message));
    }

    private Tariff findTariffOrThrow(Long id) {
        return tariffRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarife bulunamadı"));
    }
}
