package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.config.ErrorResponse;
import com.yusuf.jwt_demo.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// POST yok: geçişleri istemci değil, eşleştirici yazar.
@RestController
@RequestMapping("/api/passages")
@Tag(name = "Passages", description = "Geçişler: girişi ve çıkışı eşleşmiş, ücreti belli yolculuklar.")
@RequiredArgsConstructor
public class PassageController {

    private final PassageService service;
    private final UserService userService;

    @GetMapping
    @Operation(summary = "Bütün geçişleri listele",
            description = "**Rol:** OPERATOR, ADMIN. Sayfalı gelir, en son çıkan üsttedir.")
    @ApiResponse(responseCode = "200", description = "`content` geçişler, `page` sayfa bilgisi")
    @ApiResponse(responseCode = "400", description = "Geçersiz sayfa bilgisi",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public PagedModel<PassageResponseDto> list(
            @Parameter(description = "Sayfa numarası, 0'dan başlar")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Sayfadaki kayıt sayısı, en fazla 100")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(service.list(PageRequest.of(page, size)));
    }

    @GetMapping("/mine")
    @Operation(summary = "Kendi geçişlerim",
            description = "**Rol:** giriş yapmış herkes. Token sahibinin plakasının geçişleri, en son çıkan üstte. "
                    + "Kayıtlı plakası olmayan kullanıcıya boş liste döner.")
    @ApiResponse(responseCode = "200", description = "Kullanıcının geçişleri")
    public List<PassageResponseDto> mine(Authentication auth) {
        return service.listByPlate(userService.plateOf(auth.getName()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Tek geçiş getir", description = "**Rol:** OPERATOR, ADMIN")
    @ApiResponse(responseCode = "200", description = "Kayıt bulundu")
    @ApiResponse(responseCode = "404", description = "Bu id ile kayıt yok",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public PassageResponseDto getById(@Parameter(description = "Geçiş id", example = "1") @PathVariable Long id) {
        return service.getById(id);
    }
}
