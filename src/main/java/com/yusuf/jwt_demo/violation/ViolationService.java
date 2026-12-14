package com.yusuf.jwt_demo.violation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

// Controller'la yalnızca DTO konuşur; Entity bu sınıfın dışına çıkmaz.
// "Bulunamadı" durumunu exception yerine Optional/boolean ile bildiriyoruz: 404'ü controller gövdesiz üretir,
// böylece API'nin mevcut cevapları birebir korunur.
@Service
public class ViolationService {

    private final ViolationRepository repo;

    public ViolationService(ViolationRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public List<ViolationResponseDto> listAll() {
        return repo.findAll().stream().map(ViolationResponseDto::from).toList();
    }

    @Transactional(readOnly = true)
    public Optional<ViolationResponseDto> findById(Long id) {
        return repo.findById(id).map(ViolationResponseDto::from);
    }

    // Plakayı token'dan bulmak controller'ın (OwnershipChecker) işi; service Authentication görmez.
    @Transactional(readOnly = true)
    public List<ViolationResponseDto> listByPlate(String plate) {
        if (plate == null) {
            return List.of();   // kullanıcının kayıtlı plakası yok
        }
        return repo.findByPlate(Violation.normalizePlate(plate)).stream().map(ViolationResponseDto::from).toList();
    }

    @Transactional
    public ViolationResponseDto create(ViolationRequestDto req) {
        Violation saved = repo.save(new Violation(req.plate(), req.date(), req.amount()));
        return ViolationResponseDto.from(saved);
    }

    // true: silindi, false: bu id ile kayıt yoktu
    @Transactional
    public boolean delete(Long id) {
        if (!repo.existsById(id)) {
            return false;
        }
        repo.deleteById(id);
        return true;
    }
}
