package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.config.ErrorResponse;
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
import org.springframework.web.bind.annotation.*;

// POST yok: olayları istemci değil, uygulamanın içindeki üreteç yazar.
@RestController
@RequestMapping("/api/passage-events")
@Tag(name = "Passage Events", description = "Olay defteri: gişelerden gelen giriş ve çıkış olayları.")
@RequiredArgsConstructor
public class PassageEventController {

    private final PassageEventService service;

    // PagedModel: Page doğrudan JSON'a çevrilirse biçimi Spring sürümüne göre değişebilir, bu sabittir.
    @GetMapping
    @Operation(summary = "Olayları listele",
            description = "**Rol:** OPERATOR, ADMIN. Sayfalı gelir, en yeni olay üsttedir.")
    @ApiResponse(responseCode = "200", description = "`content` olaylar, `page` sayfa bilgisi")
    @ApiResponse(responseCode = "400", description = "Bilinmeyen durum ya da geçersiz sayfa bilgisi",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public PagedModel<PassageEventResponseDto> list(
            @Parameter(description = "Yalnızca bu durumdaki olaylar. Boşsa hepsi.")
            @RequestParam(required = false) PassageEventStatus status,
            @Parameter(description = "Sayfa numarası, 0'dan başlar")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Sayfadaki kayıt sayısı, en fazla 100")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(service.list(status, PageRequest.of(page, size)));
    }
}
