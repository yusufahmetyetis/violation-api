package com.yusuf.jwt_demo.violation;

import com.yusuf.jwt_demo.plate.PlateNormalizer;
import com.yusuf.jwt_demo.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("ownership")          // @PreAuthorize içinde @ownership adıyla çağrılıyor
@RequiredArgsConstructor
public class OwnershipChecker {

    private final UserService userService;
    private final ViolationRepository violationRepo;

    public boolean ownsViolation(Long violationId, Authentication auth) {
        String plate = userService.plateOf(auth.getName());   // getName() = token'daki "sub" (kullanıcı adı)
        return plate != null && violationRepo.findById(violationId)
                .map(v -> PlateNormalizer.normalize(plate).equals(v.getPlate()))   // kayıtlar normalize tutuluyor
                .orElse(false);   // kayıt yoksa da false → 403 (var/yok bilgisini sızdırmayalım)
    }
}
