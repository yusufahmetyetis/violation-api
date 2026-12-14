package com.yusuf.jwt_demo.violation;

import com.yusuf.jwt_demo.config.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/violations")
@Tag(name = "Violations", description = "Trafik ihlali kayıtları. Her endpoint'in açıklamasında hangi rolün erişebildiği yazar.")
public class ViolationController {

    private final ViolationService service;
    private final OwnershipChecker ownership;

    public ViolationController(ViolationService service, OwnershipChecker ownership) {   // Spring enjekte eder
        this.service = service;
        this.ownership = ownership;
    }

    @GetMapping
    @Operation(summary = "Tüm ihlalleri listele", description = "**Rol:** OPERATOR, ADMIN")
    public List<ViolationResponseDto> getAll() {
        return service.listAll();
    }

    @PostMapping
    @Operation(summary = "Yeni ihlal ekle",
            description = "**Rol:** ADMIN. Başarılıysa 201 döner; yeni kaydın adresi `Location` header'ındadır.")
    @ApiResponse(responseCode = "201", description = "Kayıt oluşturuldu",
            headers = @Header(name = "Location", description = "Yeni kaydın adresi",
                    schema = @Schema(type = "string", example = "/api/violations/5")),
            content = @Content(schema = @Schema(implementation = ViolationResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Eksik/hatalı alan (ayrıntı `errors` içinde)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<ViolationResponseDto> create(@Valid @RequestBody ViolationRequestDto req) {
        ViolationResponseDto saved = service.create(req);
        // 201 Created + Location header: "yeni kaynak şu adreste"
        return ResponseEntity.created(URI.create("/api/violations/" + saved.id())).body(saved);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "İhlal sil", description = "**Rol:** ADMIN")
    @ApiResponse(responseCode = "204", description = "Silindi (gövde yok)")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok", content = @Content)
    public ResponseEntity<Void> delete(@Parameter(description = "İhlal id", example = "1") @PathVariable Long id) {
        return service.delete(id)
                ? ResponseEntity.noContent().build()    // 204: silindi, dönecek gövde yok
                : ResponseEntity.notFound().build();    // 404
    }

    // USER: sadece kendi plakasının ihlalleri
    @GetMapping("/mine")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Kendi ihlallerim",
            description = "**Rol:** USER. Token sahibinin plakasına kayıtlı ihlaller döner.")
    public List<ViolationResponseDto> mine(Authentication auth) {
        return service.listByPlate(ownership.plateOf(auth));   // plaka yoksa (null) boş liste
    }

    // OPERATOR/ADMIN: her kayıt. USER: sadece kendi kaydı, değilse 403
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN') or @ownership.ownsViolation(#id, authentication)")
    @Operation(summary = "Tek ihlal getir",
            description = "**Rol:** OPERATOR, ADMIN her kaydı görür. USER yalnızca kendi plakasına ait kaydı görür; "
                    + "başkasının kaydı ya da var olmayan bir id için 403 alır (kaydın varlığı sızdırılmaz).")
    @ApiResponse(responseCode = "200", description = "Kayıt bulundu")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok (yalnızca OPERATOR/ADMIN)", content = @Content)
    public ResponseEntity<ViolationResponseDto> getById(@Parameter(description = "İhlal id", example = "1") @PathVariable Long id) {
        return service.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
