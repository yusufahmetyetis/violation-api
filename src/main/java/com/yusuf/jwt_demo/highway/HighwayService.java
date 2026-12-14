package com.yusuf.jwt_demo.highway;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

// Controller'la yalnızca DTO konuşur; Entity bu sınıfın dışına çıkmaz.
// İş kuralları (kod normalizasyonu, active/createdAt'ı sunucunun belirlemesi) burada.
@Service
@RequiredArgsConstructor
public class HighwayService {

    private final HighwayRepository repo;

    @Transactional(readOnly = true)
    public List<HighwayResponseDto> listActive() {
        return repo.findByActiveTrue().stream().map(HighwayResponseDto::from).toList();
    }

    @Transactional(readOnly = true)
    public HighwayResponseDto get(Long id) {
        return HighwayResponseDto.from(findOrThrow(id));
    }

    @Transactional
    public HighwayResponseDto create(HighwayRequestDto req) {
        String code = normalizeCode(req.code());
        if (repo.existsByCode(code)) {
            throw new DuplicateHighwayCodeException();
        }
        Highway highway = new Highway();
        applyRequest(highway, code, req);
        highway.setActive(true);                 // yeni otoyol her zaman aktif başlar
        highway.setCreatedAt(Instant.now());     // kullanıcı değil sunucu belirler
        return HighwayResponseDto.from(repo.save(highway));
    }

    @Transactional
    public HighwayResponseDto update(Long id, HighwayRequestDto req) {
        Highway highway = findOrThrow(id);
        String code = normalizeCode(req.code());
        if (repo.existsByCodeAndIdNot(code, id)) {   // kendisi hariç
            throw new DuplicateHighwayCodeException();
        }
        applyRequest(highway, code, req);
        return HighwayResponseDto.from(highway);   // save() gerekmiyor: dirty checking
    }

    @Transactional
    public void deactivate(Long id) {
        findOrThrow(id).setActive(false);   // kayıt silinmez, pasife çekilir
    }

    // POST ve PUT'ta istemcinin değiştirebileceği alanlar: yalnızca bu dördü.
    private void applyRequest(Highway highway, String code, HighwayRequestDto req) {
        highway.setCode(code);
        highway.setName(req.name());
        highway.setOperator(req.operator());
        highway.setTollType(req.tollType());
    }

    // " o-7 " → "O-7". Locale.ROOT: Türkçe locale'de "i" → "İ" olmasın.
    private static String normalizeCode(String code) {
        return code == null ? null : code.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    // İç kullanım: update ve deactivate entity'nin kendisine ihtiyaç duyar. Dışarıya açılmaz (private).
    private Highway findOrThrow(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Otoyol bulunamadı"));
    }
}