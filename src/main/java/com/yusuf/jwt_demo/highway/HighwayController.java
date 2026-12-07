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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/highways")
@Tag(name = "Highways", description = "Otoyollar. Her endpoint'in açıklamasında hangi rolün erişebildiği yazar.")
public class HighwayController {

    private final HighwayService service;

    public HighwayController(HighwayService service) {
        this.service = service;
    }

    // POST ve PUT'un gövdesi. Kullanıcı yalnızca bu 4 alanı gönderebilir; id, active, createdAt sunucunun.
    @Schema(description = "Otoyol ekleme / güncelleme isteği")
    public record HighwayRequest(
            @Schema(description = "Kısa resmi numara", example = "O-7", maxLength = 10)
            @NotBlank(message = "kod boş olamaz") @Size(max = 10, message = "kod en fazla 10 karakter olabilir")
            String code,

            @Schema(description = "Otoyolun adı", example = "Kuzey Marmara Otoyolu", maxLength = 100)
            @NotBlank(message = "ad boş olamaz") @Size(max = 100, message = "ad en fazla 100 karakter olabilir")
            String name,

            @Schema(description = "İşletmeci", example = "ICA", maxLength = 100)
            @NotBlank(message = "işletmeci boş olamaz") @Size(max = 100, message = "işletmeci en fazla 100 karakter olabilir")
            String operator,

            @Schema(description = "Ücretlendirme tipi", example = "CLOSED")
            @NotNull(message = "ücretlendirme tipi zorunlu")
            TollType tollType) { }

    @GetMapping
    @Operation(summary = "Aktif otoyolları listele", description = "**Rol:** giriş yapmış herkes. Pasif otoyollar listede yer almaz.")
    public List<Highway> list() {
        return service.listActive();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Tek otoyol getir", description = "**Rol:** giriş yapmış herkes. Pasif otoyollar da görülebilir.")
    @ApiResponse(responseCode = "200", description = "Kayıt bulundu")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public Highway get(@Parameter(description = "Otoyol id", example = "4") @PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @Operation(summary = "Yeni otoyol ekle",
            description = "**Rol:** ADMIN. Başarılıysa 201 döner; yeni kaydın adresi `Location` header'ındadır.")
    @ApiResponse(responseCode = "201", description = "Kayıt oluşturuldu",
            headers = @Header(name = "Location", description = "Yeni kaydın adresi",
                    schema = @Schema(type = "string", example = "/api/highways/6")),
            content = @Content(schema = @Schema(implementation = Highway.class)))
    @ApiResponse(responseCode = "400", description = "Eksik/hatalı alan (ayrıntı `errors` içinde)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Bu kod başka bir otoyolda kullanılıyor",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Highway> create(@Valid @RequestBody HighwayRequest req) {
        Highway saved = service.create(req.code(), req.name(), req.operator(), req.tollType());
        return ResponseEntity.created(URI.create("/api/highways/" + saved.getId())).body(saved);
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
    public Highway update(@Parameter(description = "Otoyol id", example = "4") @PathVariable Long id,
                          @Valid @RequestBody HighwayRequest req) {
        return service.update(id, req.code(), req.name(), req.operator(), req.tollType());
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