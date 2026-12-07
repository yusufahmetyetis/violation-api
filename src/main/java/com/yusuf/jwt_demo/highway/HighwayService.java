package com.yusuf.jwt_demo.highway;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class HighwayService {

    private final HighwayRepository repo;

    public HighwayService(HighwayRepository repo) {   // Spring enjekte eder
        this.repo = repo;
    }

    // Liste: yalnızca aktif otoyollar
    @Transactional(readOnly = true)
    public List<Highway> listActive() {
        return repo.findByActiveTrue();
    }

    // Tek kayıt: pasif olanlar da görülebilir. Yoksa 404.
    @Transactional(readOnly = true)
    public Highway get(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Otoyol bulunamadı"));
    }

    @Transactional
    public Highway create(String code, String name, String operator, TollType tollType) {
        // Önce normalleştir, SONRA kontrol et: " o-7 " ile "O-7" aynı kod sayılsın
        if (repo.existsByCode(Highway.normalizeCode(code))) {
            throw new DuplicateHighwayCodeException();
        }
        return repo.save(new Highway(code, name, operator, tollType));
    }

    @Transactional
    public Highway update(Long id, String code, String name, String operator, TollType tollType) {
        Highway highway = get(id);   // yoksa burada 404 fırlar
        if (repo.existsByCodeAndIdNot(Highway.normalizeCode(code), id)) {   // kendisi hariç
            throw new DuplicateHighwayCodeException();
        }
        highway.update(code, name, operator, tollType);
        return highway;   // save() gerekmiyor, açıklamaya bak
    }

    // Silmez, pasife çeker. Zaten pasifse yine aynı sonuç (idempotent).
    @Transactional
    public void deactivate(Long id) {
        get(id).deactivate();
    }
}