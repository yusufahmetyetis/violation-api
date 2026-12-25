package com.yusuf.jwt_demo.highway.plaza;

import com.yusuf.jwt_demo.highway.Highway;
import com.yusuf.jwt_demo.highway.HighwayRepository;
import com.yusuf.jwt_demo.highway.TollType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

// Gişe kuralları burada. Controller'la yalnızca DTO konuşur.
@Service
@RequiredArgsConstructor
public class PlazaService {

    private final PlazaRepository plazaRepo;
    private final HighwayRepository highwayRepo;
    private final LaneRepository laneRepo;

    @Transactional(readOnly = true)
    public List<PlazaResponseDto> listActive(Long highwayId) {
        findHighwayOrThrow(highwayId);   // olmayan otoyol boş liste değil, 404 dönsün
        return plazaRepo.findByHighwayIdAndActiveTrue(highwayId).stream().map(PlazaResponseDto::from).toList();
    }

    @Transactional(readOnly = true)
    public PlazaResponseDto get(Long id) {
        return PlazaResponseDto.from(findPlazaOrThrow(id));
    }

    @Transactional
    public PlazaResponseDto create(Long highwayId, PlazaRequestDto req) {
        Highway highway = findHighwayOrThrow(highwayId);
        requireOpenForPlazas(highway);

        String code = normalizeCode(req.code());
        if (plazaRepo.existsByHighwayIdAndCode(highwayId, code)) {
            throw new DuplicatePlazaCodeException();
        }

        Plaza plaza = new Plaza();
        plaza.setHighway(highway);
        plaza.setCode(code);
        plaza.setName(req.name());
        plaza.setActive(true);               // yeni gişe her zaman aktif başlar
        plaza.setCreatedAt(Instant.now());   // kullanıcı değil sunucu belirler
        return PlazaResponseDto.from(plazaRepo.save(plaza));
    }

    @Transactional
    public PlazaResponseDto update(Long id, PlazaRequestDto req) {
        Plaza plaza = findPlazaOrThrow(id);
        String code = normalizeCode(req.code());
        if (plazaRepo.existsByHighwayIdAndCodeAndIdNot(plaza.getHighway().getId(), code, id)) {   // kendisi hariç
            throw new DuplicatePlazaCodeException();
        }
        plaza.setCode(code);
        plaza.setName(req.name());
        return PlazaResponseDto.from(plaza);   // save() gerekmiyor: dirty checking
    }

    @Transactional
    public void deactivate(Long id) {
        Plaza plaza = findPlazaOrThrow(id);
        requireNoActiveLanes(id);
        plaza.setActive(false);   // kayıt silinmez, pasife çekilir
    }

    // Gişe yalnızca aktif ve kapalı sistem bir otoyola eklenebilir.
    private static void requireOpenForPlazas(Highway highway) {
        if (!highway.isActive()) {
            throw new PlazaConflictException("Pasif otoyola gişe eklenemez");
        }
        if (highway.getTollType() != TollType.CLOSED) {
            throw new PlazaConflictException("Yalnızca kapalı sistem otoyola gişe eklenebilir");
        }
    }

    // Önce şeritler kapatılır, sonra gişe.
    private void requireNoActiveLanes(Long plazaId) {
        if (laneRepo.existsByPlazaIdAndActiveTrue(plazaId)) {
            throw new PlazaConflictException("Aktif şeridi olan gişe kapatılamaz");
        }
    }

    // " gebze " → "GEBZE". Locale.ROOT: Türkçe locale'de "i" → "İ" olmasın.
    private static String normalizeCode(String code) {
        return code.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    private Highway findHighwayOrThrow(Long id) {
        return highwayRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Otoyol bulunamadı"));
    }

    private Plaza findPlazaOrThrow(Long id) {
        return plazaRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Gişe bulunamadı"));
    }
}