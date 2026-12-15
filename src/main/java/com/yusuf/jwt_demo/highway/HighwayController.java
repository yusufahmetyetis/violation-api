package com.yusuf.jwt_demo.highway;

import com.yusuf.jwt_demo.config.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/highways")
@Tag(name = "Highways", description = "Otoyollar. Her endpoint'in açıklamasında hangi rolün erişebildiği yazar.")
@RequiredArgsConstructor   // Spring, final alanı bu constructor ile enjekte eder
public class HighwayController {

    private final HighwayService service;

    @GetMapping
    @Operation(summary = "Aktif otoyolları listele", description = "**Rol:** giriş yapmış herkes. Pasif otoyollar listede yer almaz.")
    public List<HighwayResponseDto> list() {
        return service.listActive();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Tek otoyol getir", description = "**Rol:** giriş yapmış herkes. Pasif otoyollar da görülebilir.")
    @ApiResponse(responseCode = "200", description = "Kayıt bulundu")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public HighwayResponseDto get(@Parameter(description = "Otoyol id", example = "4") @PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @Operation(summary = "Yeni otoyol ekle",
            description = "**Rol:** ADMIN. Başarılıysa 201 döner; yeni kaydın adresi `Location` header'ındadır.")
    @ApiResponse(responseCode = "201", description = "Kayıt oluşturuldu",
            headers = @Header(name = "Location", description = "Yeni kaydın adresi",
                    schema = @Schema(type = "string", example = "/api/highways/6")),
            content = @Content(schema = @Schema(implementation = HighwayResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Eksik/hatalı alan (ayrıntı `errors` içinde)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Bu kod başka bir otoyolda kullanılıyor",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<HighwayResponseDto> create(@Valid @RequestBody HighwayRequestDto req) {
        HighwayResponseDto saved = service.create(req);
        return ResponseEntity.created(URI.create("/api/highways/" + saved.id())).body(saved);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Otoyol güncelle", description = "**Rol:** ADMIN")
    @ApiResponse(responseCode = "200", description = "Güncellendi")
    @ApiResponse(responseCode = "400", description = "Eksik/hatalı alan (ayrıntı `errors` içinde)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Bu kod başka bir otoyolda kullanılıyor",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public HighwayResponseDto update(@Parameter(description = "Otoyol id", example = "4") @PathVariable Long id,
                          @Valid @RequestBody HighwayRequestDto req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Otoyolu pasife çek",
            description = "**Rol:** ADMIN. Kayıt silinmez, `active=false` olur. Zaten pasifse yine 204 döner.")
    @ApiResponse(responseCode = "204", description = "Pasife çekildi (gövde yok)")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Void> deactivate(@Parameter(description = "Otoyol id", example = "4") @PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}