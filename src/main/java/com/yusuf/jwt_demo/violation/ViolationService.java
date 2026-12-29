package com.yusuf.jwt_demo.violation;

import com.yusuf.jwt_demo.plate.PlateNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

// Controller'la yalnızca DTO konuşur; Entity bu sınıfın dışına çıkmaz.
// "Bulunamadı" durumunu exception yerine Optional/boolean ile bildiriyoruz: 404'ü controller gövdesiz üretir,
// böylece API'nin mevcut cevapları birebir korunur.
// İş kuralları burada. Plaka kuralı passage paketiyle ortak olduğu için PlateNormalizer'da.
@Service
@RequiredArgsConstructor
public class ViolationService {

    private final ViolationRepository repo;

    @Transactional(readOnly = true)
    public List<ViolationResponseDto> listAll() {
        return repo.findAll().stream().map(ViolationResponseDto::from).toList();
    }

    @Transactional(readOnly = true)
    public Optional<ViolationResponseDto> findById(Long id) {
        return repo.findById(id).map(ViolationResponseDto::from);
    }

    // Plakayı token'dan bulmak controller'ın işi (UserService.plateOf); service Authentication görmez.
    @Transactional(readOnly = true)
    public List<ViolationResponseDto> listByPlate(String plate) {
        if (plate == null) {
            return List.of();   // kullanıcının kayıtlı plakası yok
        }
        return repo.findByPlate(PlateNormalizer.normalize(plate)).stream().map(ViolationResponseDto::from).toList();
    }

    @Transactional
    public ViolationResponseDto create(ViolationRequestDto req) {
        Violation violation = new Violation();
        violation.setPlate(PlateNormalizer.normalize(req.plate()));   // kayıt hep tek biçimde tutulur
        violation.setDate(req.date());
        violation.setAmount(req.amount());
        return ViolationResponseDto.from(repo.save(violation));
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
