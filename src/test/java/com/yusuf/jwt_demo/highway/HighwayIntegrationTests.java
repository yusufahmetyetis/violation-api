package com.yusuf.jwt_demo.highway;

import com.jayway.jsonpath.JsonPath;
import com.yusuf.jwt_demo.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Otoyol uç noktalarını uçtan uca test eder: gerçek login → gerçek JWT → güvenlik kuralları →
 * controller → service → Testcontainers'taki gerçek PostgreSQL.
 * Demo verisi V6'dan gelir (O-1, O-4, O-5, O-7 aktif; O-99 pasif).
 * Veritabanı tüm test sınıflarında ortak: her test V6'da olmayan, kendine ait 'T-' kodları kullanır.
 */
class HighwayIntegrationTests extends IntegrationTestSupport {

    // ---------------------------------------------------------------- yardımcılar

    private static String body(String code) {
        return """
                {"code":"%s","name":"Test Otoyolu","operator":"KGM","tollType":"CLOSED"}
                """.formatted(code);
    }

    /** ADMIN olarak otoyol ekler, yeni kaydın id'sini döner. */
    private long createAsAdmin(String code) throws Exception {
        String json = mvc.perform(post("/api/highways").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body(code)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    // ---------------------------------------------------------------- ekleme

    @Test
    @DisplayName("ADMIN ekler → 201, Location header'ı, kod normalleştirilmiş, aktif")
    void adminCreates() throws Exception {
        mvc.perform(post("/api/highways").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body(" t-901 ")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/highways/")))
                .andExpect(jsonPath("$.code", is("T-901")))
                .andExpect(jsonPath("$.active", is(true)));
    }

    @Test
    @DisplayName("OPERATOR ekleyemez → 403")
    void operatorCannotCreate() throws Exception {
        mvc.perform(post("/api/highways").header("Authorization", bearer(operator()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-911")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Aynı kod (normalleştirilmiş hâli) ikinci kez eklenemez → 409, errors.code dolu")
    void duplicateCodeConflicts() throws Exception {
        createAsAdmin(" t-902 ");
        mvc.perform(post("/api/highways").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-902")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.error", is("Conflict")))
                .andExpect(jsonPath("$.errors.code").isString());
    }

    @Test
    @DisplayName("Eksik alan → 400, hangi alanın hatalı olduğu errors içinde")
    void missingFieldIsBadRequest() throws Exception {
        mvc.perform(post("/api/highways").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"T-906\",\"operator\":\"KGM\",\"tollType\":\"CLOSED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").isString());
    }

    // ---------------------------------------------------------------- okuma

    @Test
    @DisplayName("Token olmadan liste → 401")
    void listWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/highways"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Liste yalnızca aktif otoyolları gösterir (O-99 yok), USER da okuyabilir")
    void listShowsOnlyActive() throws Exception {
        mvc.perform(get("/api/highways").header("Authorization", bearer(user())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", hasItem("O-7")))
                .andExpect(jsonPath("$[*].code", not(hasItem("O-99"))))
                .andExpect(jsonPath("$[*].active", everyItem(is(true))));
    }

    @Test
    @DisplayName("Olmayan id → 404, ErrorResponse formatında")
    void unknownIdIsNotFound() throws Exception {
        mvc.perform(get("/api/highways/999999").header("Authorization", bearer(user())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Otoyol bulunamadı")))
                .andExpect(jsonPath("$.path", is("/api/highways/999999")));
    }

    // ---------------------------------------------------------------- güncelleme

    @Test
    @DisplayName("USER güncelleyemez → 403 (tuzak 1)")
    void userCannotUpdate() throws Exception {
        mvc.perform(put("/api/highways/1").header("Authorization", bearer(user()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("O-1")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Kod güncellenebilir; kendi kodunu tekrar göndermek çakışma sayılmaz; başkasının kodu → 409")
    void updateCode() throws Exception {
        long id = createAsAdmin("T-904");
        String token = bearer(admin());

        // Kendi koduyla güncelleme: "kendisi hariç" kontrolü sayesinde 200
        mvc.perform(put("/api/highways/" + id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-904")))
                .andExpect(status().isOk());

        // Yeni koda geçiş
        mvc.perform(put("/api/highways/" + id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body(" t-905 ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("T-905")));

        // Başka bir otoyolun kodu
        mvc.perform(put("/api/highways/" + id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body("O-7")))
                .andExpect(status().isConflict());
    }

    // ---------------------------------------------------------------- pasife çekme

    @Test
    @DisplayName("DELETE silmez pasife çeker; ikinci DELETE de 204; kayıt id ile görülür, listede görünmez")
    void deleteDeactivates() throws Exception {
        long id = createAsAdmin("T-903");
        String token = bearer(admin());

        mvc.perform(delete("/api/highways/" + id).header("Authorization", token))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/highways/" + id).header("Authorization", token))
                .andExpect(status().isNoContent());   // idempotent

        mvc.perform(get("/api/highways/" + id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(false)));
        mvc.perform(get("/api/highways").header("Authorization", token))
                .andExpect(jsonPath("$[*].code", not(hasItem("T-903"))));
    }
}
