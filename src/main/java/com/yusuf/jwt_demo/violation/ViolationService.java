package com.yusuf.jwt_demo.violation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Controller'la yalnızca DTO konuşur; Entity bu sınıfın dışına çıkmaz.
// "Bulunamadı" durumunu exception yerine Optional/boolean ile bildiriyoruz: 404'ü controller gövdesiz üretir,
// böylece API'nin mevcut cevapları birebir korunur.
// İş kuralları (plaka normalizasyonu) burada.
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

    // Plakayı token'dan bulmak controller'ın (OwnershipChecker) işi; service Authentication görmez.
    @Transactional(readOnly = true)
    public List<ViolationResponseDto> listByPlate(String plate) {
        if (plate == null) {
            return List.of();   // kullanıcının kayıtlı plakası yok
        }
        return repo.findByPlate(normalizePlate(plate)).stream().map(ViolationResponseDto::from).toList();
    }

    @Transactional
    public ViolationResponseDto create(ViolationRequestDto req) {
        Violation violation = new Violation();
        violation.setPlate(normalizePlate(req.plate()));   // kayıt hep tek biçimde tutulur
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

    // "34 a 0261 " → "34A0261". Sahiplik kontrolü plakayı birebir karşılaştırdığı için kayıt hep tek biçimde tutulur.
    // Locale.ROOT: Türkçe locale'de "i".toUpperCase() → "İ" olur, plaka karşılaştırması bozulur.
    // public static: OwnershipChecker ve PlateNormalizationTests de kullanıyor; nesne gerektirmeyen saf bir kural.
    public static String normalizePlate(String plate) {
        return plate == null ? null : plate.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }
}
