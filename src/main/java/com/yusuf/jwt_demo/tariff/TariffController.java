package com.yusuf.jwt_demo.tariff;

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
@RequestMapping("/api/tariffs")
@Tag(name = "Tariffs", description = "Tarifeler. Her endpoint'in açıklamasında hangi rolün erişebildiği yazar.")
@RequiredArgsConstructor
public class TariffController {

    private final TariffService service;

    @GetMapping
    @Operation(summary = "Tarifeleri listele",
            description = "**Rol:** giriş yapmış herkes. Giriş gişesi, çıkış gişesi ve araç sınıfı sırasıyla gelir.")
    @ApiResponse(responseCode = "200", description = "Bütün tarifeler")
    public List<TariffResponseDto> list() {
        return service.list();
    }

    @PostMapping
    @Operation(summary = "Tarife ekle",
            description = "**Rol:** ADMIN. Her yön ayrı tarifedir. Başarılıysa 201 döner; tutarı güncellemek için "
                    + "kullanılacak adres `Location` header'ındadır.")
    @ApiResponse(responseCode = "201", description = "Kayıt oluşturuldu",
            headers = @Header(name = "Location", description = "Yeni kaydın adresi",
                    schema = @Schema(type = "string", example = "/api/tariffs/1")),
            content = @Content(schema = @Schema(implementation = TariffResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Eksik/hatalı alan (ayrıntı `errors` içinde)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Giriş ya da çıkış gişesi yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409",
            description = "Aynı tarife var, gişeler aynı ya da farklı otoyollarda, gişe ya da otoyol pasif",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<TariffResponseDto> create(@Valid @RequestBody TariffRequestDto req) {
        TariffResponseDto saved = service.create(req);
        return ResponseEntity.created(URI.create("/api/tariffs/" + saved.id())).body(saved);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Tarifenin tutarını güncelle",
            description = "**Rol:** ADMIN. Yalnızca tutar değişir; gişeler ve araç sınıfı değiştirilemez.")
    @ApiResponse(responseCode = "200", description = "Tutar güncellendi")
    @ApiResponse(responseCode = "400", description = "Eksik/hatalı tutar (ayrıntı `errors` içinde)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public TariffResponseDto updateAmount(@Parameter(description = "Tarife id", example = "1") @PathVariable Long id,
                                          @Valid @RequestBody TariffAmountRequestDto req) {
        return service.updateAmount(id, req);
    }
}
