package com.yusuf.jwt_demo.highway.plaza;

import com.yusuf.jwt_demo.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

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

// Gişe uç noktalarını uçtan uca test eder. Test gişelerinin kodu 'T-' ile başlar.
class PlazaIntegrationTests extends IntegrationTestSupport {

    // V6'daki demo otoyol: O-4, aktif ve kapalı sistem
    private static final String O4_PLAZAS = "/api/highways/2/plazas";

    private static String body(String code) {
        return """
                {"code":"%s","name":"Test Gişesi"}
                """.formatted(code);
    }

    // ADMIN olarak O-4'e gişe ekler, yeni gişenin adresini döner: /api/plazas/7
    private String createAsAdmin(String code) throws Exception {
        return mvc.perform(post(O4_PLAZAS).header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body(code)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    @Test
    @DisplayName("ADMIN gişe ekler → 201, kod normalleştirilmiş, aktif")
    void adminCreates() throws Exception {
        mvc.perform(post(O4_PLAZAS).header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body(" t-101 ")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/plazas/")))
                .andExpect(jsonPath("$.highwayId", is(2)))
                .andExpect(jsonPath("$.code", is("T-101")))
                .andExpect(jsonPath("$.active", is(true)));
    }

    @Test
    @DisplayName("USER ve OPERATOR gişe ekleyemez → 403")
    void onlyAdminCanCreate() throws Exception {
        mvc.perform(post(O4_PLAZAS).header("Authorization", bearer(user()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-102")))
                .andExpect(status().isForbidden());
        mvc.perform(post(O4_PLAZAS).header("Authorization", bearer(operator()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-102")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("USER gişe güncelleyemez ve kapatamaz → 403")
    void userCannotUpdateOrDelete() throws Exception {
        mvc.perform(put("/api/plazas/1").header("Authorization", bearer(user()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-102")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/plazas/1").header("Authorization", bearer(user())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("USER gişeleri listeleyebilir → 200, token yoksa → 401")
    void listNeedsLogin() throws Exception {
        mvc.perform(get(O4_PLAZAS).header("Authorization", bearer(user())))
                .andExpect(status().isOk());
        mvc.perform(get(O4_PLAZAS))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Aynı kod aynı otoyola ikinci kez eklenemez → 409")
    void duplicateCodeConflicts() throws Exception {
        createAsAdmin("T-103");
        mvc.perform(post(O4_PLAZAS).header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body(" t-103 ")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.code").isString());
    }

    @Test
    @DisplayName("Pasif otoyola (O-99) gişe eklenemez → 409")
    void passiveHighwayConflicts() throws Exception {
        mvc.perform(post("/api/highways/5/plazas").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-104")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Pasif otoyola gişe eklenemez")));
    }

    @Test
    @DisplayName("Kapalı sistem olmayan otoyola (O-1) gişe eklenemez → 409")
    void fixedPointHighwayConflicts() throws Exception {
        mvc.perform(post("/api/highways/1/plazas").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-105")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Yalnızca kapalı sistem otoyola gişe eklenebilir")));
    }

    @Test
    @DisplayName("Olmayan otoyola gişe eklenemez → 404")
    void unknownHighwayIsNotFound() throws Exception {
        mvc.perform(post("/api/highways/999999/plazas").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-106")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Otoyol bulunamadı")));
    }

    @Test
    @DisplayName("Boş kod → 400, hatalı alan errors içinde")
    void blankCodeIsBadRequest() throws Exception {
        mvc.perform(post(O4_PLAZAS).header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(body("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").isString());
    }

    @Test
    @DisplayName("Kod güncellenir; kendi kodu çakışma sayılmaz; başka gişenin kodu → 409")
    void updateCode() throws Exception {
        createAsAdmin("T-107");
        String plaza = createAsAdmin("T-108");
        String token = bearer(admin());

        mvc.perform(put(plaza).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-108")))
                .andExpect(status().isOk());
        mvc.perform(put(plaza).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body(" t-109 ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("T-109")));
        mvc.perform(put(plaza).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body("T-107")))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("DELETE silmez, pasife çeker: gişe id ile görülür, listede görünmez")
    void deleteDeactivates() throws Exception {
        String plaza = createAsAdmin("T-110");
        String token = bearer(admin());

        mvc.perform(delete(plaza).header("Authorization", token))
                .andExpect(status().isNoContent());
        mvc.perform(get(plaza).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(false)));
        mvc.perform(get(O4_PLAZAS).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", not(hasItem("T-110"))));
    }
}
