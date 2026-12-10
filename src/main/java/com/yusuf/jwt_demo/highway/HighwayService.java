package com.yusuf.jwt_demo.highway;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Controller'la yalnızca DTO konuşur; Entity bu sınıfın dışına çıkmaz.
// Dönüşüm transaction içinde yapılır: ileride gişe gibi tembel yüklenen ilişkiler de güvenle okunur.
@Service
public class HighwayService {

    private final HighwayRepository repo;

    public HighwayService(HighwayRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public List<HighwayResponse> listActive() {
        return repo.findByActiveTrue().stream().map(HighwayResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public HighwayResponse get(Long id) {
        return HighwayResponse.from(findOrThrow(id));
    }

    @Transactional
    public HighwayResponse create(HighwayRequest req) {
        if (repo.existsByCode(Highway.normalizeCode(req.code()))) {
            throw new DuplicateHighwayCodeException();
        }
        Highway saved = repo.save(new Highway(req.code(), req.name(), req.operator(), req.tollType()));
        return HighwayResponse.from(saved);
    }

    @Transactional
    public HighwayResponse update(Long id, HighwayRequest req) {
        Highway highway = findOrThrow(id);
        if (repo.existsByCodeAndIdNot(Highway.normalizeCode(req.code()), id)) {   // kendisi hariç
            throw new DuplicateHighwayCodeException();
        }
        highway.update(req.code(), req.name(), req.operator(), req.tollType());
        return HighwayResponse.from(highway);   // save() gerekmiyor: dirty checking
    }

    @Transactional
    public void deactivate(Long id) {
        findOrThrow(id).deactivate();
    }

    // İç kullanım: update ve deactivate entity'nin kendisine ihtiyaç duyar. Dışarıya açılmaz (private).
    private Highway findOrThrow(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Otoyol bulunamadı"));
    }
}