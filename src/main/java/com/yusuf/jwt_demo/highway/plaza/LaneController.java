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
@RequestMapping("/api")   // iki adres kökü var: /plazas/{plazaId}/lanes ve /lanes/{id}
@Tag(name = "Lanes", description = "Şeritler. Her endpoint'in açıklamasında hangi rolün erişebildiği yazar.")
@RequiredArgsConstructor
public class LaneController {

    private final LaneService service;

    @GetMapping("/plazas/{plazaId}/lanes")
    @Operation(summary = "Gişenin aktif şeritlerini listele", description = "**Rol:** giriş yapmış herkes. Pasif şeritler listede yer almaz.")
    @ApiResponse(responseCode = "200", description = "Aktif şeritler")
    @ApiResponse(responseCode = "404", description = "Gişe yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public List<LaneResponseDto> list(@Parameter(description = "Gişe id", example = "1") @PathVariable Long plazaId) {
        return service.listActive(plazaId);
    }

    @PostMapping("/plazas/{plazaId}/lanes")
    @Operation(summary = "Gişeye şerit ekle",
            description = "**Rol:** ADMIN. Başarılıysa 201 döner; yeni kaydın adresi `Location` header'ındadır.")
    @ApiResponse(responseCode = "201", description = "Kayıt oluşturuldu",
            headers = @Header(name = "Location", description = "Yeni kaydın adresi",
                    schema = @Schema(type = "string", example = "/api/lanes/1")),
            content = @Content(schema = @Schema(implementation = LaneResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Eksik/hatalı alan (ayrıntı `errors` içinde)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Gişe yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Numara bu gişede kullanılıyor, gişe ya da otoyol pasif",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<LaneResponseDto> create(
            @Parameter(description = "Gişe id", example = "1") @PathVariable Long plazaId,
            @Valid @RequestBody LaneRequestDto req) {
        LaneResponseDto saved = service.create(plazaId, req);
        return ResponseEntity.created(URI.create("/api/lanes/" + saved.id())).body(saved);
    }

    @GetMapping("/lanes/{id}")
    @Operation(summary = "Tek şerit getir", description = "**Rol:** giriş yapmış herkes. Pasif şeritler de görülebilir.")
    @ApiResponse(responseCode = "200", description = "Kayıt bulundu")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public LaneResponseDto get(@Parameter(description = "Şerit id", example = "1") @PathVariable Long id) {
        return service.get(id);
    }

    @DeleteMapping("/lanes/{id}")
    @Operation(summary = "Şeridi pasife çek",
            description = "**Rol:** ADMIN. Kayıt silinmez, `active=false` olur. Zaten pasifse yine 204 döner.")
    @ApiResponse(responseCode = "204", description = "Pasife çekildi (gövde yok)")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Void> deactivate(@Parameter(description = "Şerit id", example = "1") @PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
