package com.yusuf.jwt_demo.highway.plaza;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.time.Instant;

// Şerit kuralları burada. Controller'la yalnızca DTO konuşur.
@Service
@RequiredArgsConstructor
public class LaneService {

    private final LaneRepository laneRepo;
    private final PlazaRepository plazaRepo;

    @Transactional(readOnly = true)
    public List<LaneResponseDto> listActive(Long plazaId) {
        findPlazaOrThrow(plazaId);   // olmayan gişe boş liste değil, 404 dönsün
        return laneRepo.findByPlazaIdAndActiveTrueOrderByLaneNo(plazaId).stream().map(LaneResponseDto::from).toList();
    }

    @Transactional(readOnly = true)
    public LaneResponseDto get(Long id) {
        return LaneResponseDto.from(findLaneOrThrow(id));
    }

    @Transactional
    public LaneResponseDto create(Long plazaId, LaneRequestDto req) {
        Plaza plaza = findPlazaOrThrow(plazaId);
        requireOpenForLanes(plaza);

        if (laneRepo.existsByPlazaIdAndLaneNo(plazaId, req.laneNo())) {
            throw new DuplicateLaneNoException();
        }

        Lane lane = new Lane();
        lane.setPlaza(plaza);
        lane.setLaneNo(req.laneNo());
        lane.setLaneType(req.laneType());
        lane.setActive(true);               // yeni şerit her zaman aktif başlar
        lane.setCreatedAt(Instant.now());   // kullanıcı değil sunucu belirler
        return LaneResponseDto.from(laneRepo.save(lane));
    }

    @Transactional
    public void deactivate(Long id) {
        findLaneOrThrow(id).setActive(false);   // kayıt silinmez, pasife çekilir
    }

    // Şerit yalnızca gişesi ve otoyolu aktifse eklenebilir.
    private static void requireOpenForLanes(Plaza plaza) {
        if (!plaza.isActive()) {
            throw new PlazaConflictException("Pasif gişeye şerit eklenemez");
        }
        if (!plaza.getHighway().isActive()) {
            throw new PlazaConflictException("Pasif otoyolun gişesine şerit eklenemez");
        }
    }

    private Plaza findPlazaOrThrow(Long id) {
        return plazaRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Gişe bulunamadı"));
    }

    private Lane findLaneOrThrow(Long id) {
        return laneRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Şerit bulunamadı"));
    }
}
