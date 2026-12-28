package com.yusuf.jwt_demo.config;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import com.yusuf.jwt_demo.highway.DuplicateHighwayCodeException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import com.yusuf.jwt_demo.highway.plaza.DuplicateLaneNoException;
import com.yusuf.jwt_demo.highway.plaza.DuplicatePlazaCodeException;
import com.yusuf.jwt_demo.highway.plaza.PlazaConflictException;
import com.yusuf.jwt_demo.tariff.DuplicateTariffException;
import com.yusuf.jwt_demo.tariff.TariffConflictException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

// Controller katmanında oluşan hataları (400, 404, 405, 500...) ortak ErrorResponse formatına çevirir.
// (Token yok/geçersiz 401 ve URL kuralı 403'leri controller'a gelmeden Security filtrelerinde üretilir
//  → SecurityErrorResponses)
@Slf4j   // "log" alanını Lombok üretir: private static final Logger log = LoggerFactory.getLogger(...)
@RestControllerAdvice
public class ApiExceptionHandler {

    // @Valid başarısız: hangi alan neden hatalı, tek tek döner
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validationFailed(MethodArgumentNotValidException e,
                                                          HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(fe -> errors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ErrorResponse(Instant.now(), 400, "Bad Request",
                "İstek doğrulanamadı", request.getRequestURI(), errors));
    }

    // JSON bozuk ya da tip uyuşmuyor (ör. tarih "20.11.2026", tutar "kırk")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> unreadableBody(HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(400, "Bad Request",
                "İstek gövdesi okunamadı: JSON formatını ve alan tiplerini kontrol edin", request.getRequestURI()));
    }

    // Yoldaki/parametredeki değer tipe uymuyor: /api/violations/abc (id sayı olmalı)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> typeMismatch(MethodArgumentTypeMismatchException e,
                                                      HttpServletRequest request) {
        // Gönderilen değeri mesaja geri yazmıyoruz: kullanıcı girdisini cevaba yansıtmak gereksiz risk
        Class<?> required = e.getRequiredType();
        String message = required != null
                ? "'" + e.getName() + "' " + required.getSimpleName() + " tipinde olmalı"
                : "'" + e.getName() + "' için geçersiz değer";
        return ResponseEntity.badRequest().body(ErrorResponse.of(400, "Bad Request", message, request.getRequestURI()));
    }

    // Olmayan adres → 404, adres var ama metot yanlış (ör. PUT) → 405
    @ExceptionHandler({NoResourceFoundException.class, HttpRequestMethodNotSupportedException.class})
    public ResponseEntity<ErrorResponse> notFoundOrWrongMethod(Exception e, HttpServletRequest request) {
        boolean notFound = e instanceof NoResourceFoundException;
        HttpStatus status = notFound ? HttpStatus.NOT_FOUND : HttpStatus.METHOD_NOT_ALLOWED;
        String message = notFound ? "Bu adreste bir kaynak yok" : "Bu adres bu HTTP metodunu desteklemiyor";
        return ResponseEntity.status(status).body(ErrorResponse.of(status.value(), status.getReasonPhrase(),
                message, request.getRequestURI()));

    }

    // Service'in kendi kontrolü: "bu kod zaten var" → 409, hangi alanın çakıştığı errors içinde
    @ExceptionHandler({DuplicateHighwayCodeException.class, DuplicatePlazaCodeException.class})
    public ResponseEntity<ErrorResponse> duplicateCode(RuntimeException e, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(Instant.now(), 409, "Conflict",
                "Kayıt çakışması", request.getRequestURI(), Map.of("code", e.getMessage())));
    }

    // Aynı gişede aynı şerit numarası → 409. Çakışan alan code değil laneNo olduğu için ayrı metot.
    @ExceptionHandler(DuplicateLaneNoException.class)
    public ResponseEntity<ErrorResponse> duplicateLaneNo(DuplicateLaneNoException e, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(Instant.now(), 409, "Conflict",
                "Kayıt çakışması", request.getRequestURI(), Map.of("laneNo", e.getMessage())));
    }

    // İstek düzgün ama mevcut durumla çelişiyor (ör. pasif otoyola gişe ekleme) → 409.
    // DuplicateTariffException da burada: tek bir alan değil giriş + çıkış + sınıf üçlüsü çakıştığı için
    // errors içinde bir alanı işaret etmek yanıltıcı olurdu, açıklama message'da.
    @ExceptionHandler({PlazaConflictException.class, TariffConflictException.class, DuplicateTariffException.class})
    public ResponseEntity<ErrorResponse> stateConflict(RuntimeException e, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErrorResponse.of(409, "Conflict",
                e.getMessage(), request.getRequestURI()));
    }

    // Son güvence: veritabanı bir kuralı reddetti (ör. iki istek aynı anda aynı kodu ekledi).
    // Ayrıntı (metot, SQL, kural adı) LOGA yazılır; istemciye yalnızca anlaşılır bir mesaj gider.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> dataIntegrity(DataIntegrityViolationException e,
                                                       HttpServletRequest request) {
        log.warn("Veritabanı kuralı ihlali: {} {}", request.getMethod(), request.getRequestURI(), e);

        ConstraintViolationException cve = e.getCause() instanceof ConstraintViolationException c ? c : null;
        ConstraintViolationException.ConstraintKind kind =
                cve != null ? cve.getKind() : ConstraintViolationException.ConstraintKind.OTHER;

        // Tekrar eden değer → 409. Kural bizim bildiğimiz bir kuralsa hangi alan olduğunu da söyle.
        if (kind == ConstraintViolationException.ConstraintKind.UNIQUE) {
            String message = "Kayıt çakışması";
            Map<String, String> errors = null;
            if ("uk_highways_code".equals(cve.getConstraintName())) {
                errors = Map.of("code", "bu kod başka bir otoyolda kullanılıyor");
            } else if ("uk_plazas_highway_code".equals(cve.getConstraintName())) {
                errors = Map.of("code", "bu kod bu otoyolda başka bir gişede kullanılıyor");
            } else if ("uk_lanes_plaza_lane_no".equals(cve.getConstraintName())) {
                errors = Map.of("laneNo", "bu numara bu gişede başka bir şeritte kullanılıyor");
            } else if ("uk_tariffs_route_class".equals(cve.getConstraintName())) {
                message = "Bu giriş, çıkış ve araç sınıfı için zaten tarife var";
            }
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(Instant.now(), 409,
                    "Conflict", message, request.getRequestURI(), errors));
        }
        // Boş alan ya da izin verilmeyen değer → bu bir çakışma değil, hatalı istek → 400
        if (kind == ConstraintViolationException.ConstraintKind.NOT_NULL
                || kind == ConstraintViolationException.ConstraintKind.CHECK) {
            return ResponseEntity.badRequest().body(ErrorResponse.of(400, "Bad Request",
                    "Bir alan boş ya da izin verilen değerlerin dışında", request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErrorResponse.of(409, "Conflict",
                "Kayıt veritabanı kuralıyla çakıştı", request.getRequestURI()));
    }

    // Geri kalan her şey. Önce iki istisna:
    //  - Güvenlik hataları (@PreAuthorize'ın 403'ü vb.) burada yutulursa 500 olur. Aynen geri fırlatıyoruz,
    //    Spring Security bunları SecurityErrorResponses'taki 401/403'e çevirir.
    //  - Spring'in kendi HTTP hataları (415, 406...) kendi durum koduyla, bizim formatımızda döner.
    // Gerçek bir hata ise ayrıntı loga yazılır, istemciye sadece genel mesaj gider (stack trace sızmasın).
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> unexpected(Exception e, HttpServletRequest request) throws Exception {
        if (e instanceof AccessDeniedException || e instanceof AuthenticationException) {
            throw e;
        }
        if (e instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode code = springError.getStatusCode();
            HttpStatus status = HttpStatus.resolve(code.value());
            String reason = status != null ? status.getReasonPhrase() : "Error";
            String detail = springError.getBody().getDetail();
            // detail null olabilir; ErrorResponse null alanları yazmadığı için message hiç görünmezdi
            return ResponseEntity.status(code).body(ErrorResponse.of(code.value(), reason,
                    detail != null ? detail : reason, request.getRequestURI()));
        }
        log.error("Beklenmeyen hata: {} {}", request.getMethod(), request.getRequestURI(), e);
        return ResponseEntity.internalServerError().body(ErrorResponse.of(500, "Internal Server Error",
                "Beklenmeyen bir hata oluştu", request.getRequestURI()));
    }
}
