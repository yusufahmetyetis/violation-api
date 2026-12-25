package com.yusuf.jwt_demo.highway.plaza;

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
@RequestMapping("/api")   // iki adres kökü var: /highways/{highwayId}/plazas ve /plazas/{id}
@Tag(name = "Plazas", description = "Gişeler. Her endpoint'in açıklamasında hangi rolün erişebildiği yazar.")
@RequiredArgsConstructor
public class PlazaController {

    private final PlazaService service;

    @GetMapping("/highways/{highwayId}/plazas")
    @Operation(summary = "Otoyolun aktif gişelerini listele", description = "**Rol:** giriş yapmış herkes. Pasif gişeler listede yer almaz.")
    @ApiResponse(responseCode = "200", description = "Aktif gişeler")
    @ApiResponse(responseCode = "404", description = "Otoyol yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public List<PlazaResponseDto> list(@Parameter(description = "Otoyol id", example = "4") @PathVariable Long highwayId) {
        return service.listActive(highwayId);
    }

    @PostMapping("/highways/{highwayId}/plazas")
    @Operation(summary = "Otoyola gişe ekle",
            description = "**Rol:** ADMIN. Başarılıysa 201 döner; yeni kaydın adresi `Location` header'ındadır.")
    @ApiResponse(responseCode = "201", description = "Kayıt oluşturuldu",
            headers = @Header(name = "Location", description = "Yeni kaydın adresi",
                    schema = @Schema(type = "string", example = "/api/plazas/1")),
            content = @Content(schema = @Schema(implementation = PlazaResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Eksik/hatalı alan (ayrıntı `errors` içinde)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Otoyol yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Kod bu otoyolda kullanılıyor, otoyol pasif ya da kapalı sistem değil",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<PlazaResponseDto> create(
            @Parameter(description = "Otoyol id", example = "4") @PathVariable Long highwayId,
            @Valid @RequestBody PlazaRequestDto req) {
        PlazaResponseDto saved = service.create(highwayId, req);
        return ResponseEntity.created(URI.create("/api/plazas/" + saved.id())).body(saved);
    }

    @GetMapping("/plazas/{id}")
    @Operation(summary = "Tek gişe getir", description = "**Rol:** giriş yapmış herkes. Pasif gişeler de görülebilir.")
    @ApiResponse(responseCode = "200", description = "Kayıt bulundu")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public PlazaResponseDto get(@Parameter(description = "Gişe id", example = "1") @PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/plazas/{id}")
    @Operation(summary = "Gişe güncelle", description = "**Rol:** ADMIN. Gişenin otoyolu değiştirilemez.")
    @ApiResponse(responseCode = "200", description = "Güncellendi")
    @ApiResponse(responseCode = "400", description = "Eksik/hatalı alan (ayrıntı `errors` içinde)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Bu kod bu otoyolda başka bir gişede kullanılıyor",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public PlazaResponseDto update(@Parameter(description = "Gişe id", example = "1") @PathVariable Long id,
                                   @Valid @RequestBody PlazaRequestDto req) {
        return service.update(id, req);
    }

    @DeleteMapping("/plazas/{id}")
    @Operation(summary = "Gişeyi pasife çek",
            description = "**Rol:** ADMIN. Kayıt silinmez, `active=false` olur. Zaten pasifse yine 204 döner.")
    @ApiResponse(responseCode = "204", description = "Pasife çekildi (gövde yok)")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Gişenin aktif şeridi var, önce şeritler pasife çekilmeli",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Void> deactivate(@Parameter(description = "Gişe id", example = "1") @PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}