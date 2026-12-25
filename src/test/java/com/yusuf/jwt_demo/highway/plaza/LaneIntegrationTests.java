package com.yusuf.jwt_demo.highway.plaza;

import com.yusuf.jwt_demo.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Şerit uç noktalarını uçtan uca test eder. Her test kendi gişesini açar, kodlar 'T-2' ile başlar.
class LaneIntegrationTests extends IntegrationTestSupport {

    // V6'daki demo otoyol: O-4, aktif ve kapalı sistem
    private static final String O4_PLAZAS = "/api/highways/2/plazas";

    private static String laneBody(int laneNo, String laneType) {
        return """
                {"laneNo":%d,"laneType":"%s"}
                """.formatted(laneNo, laneType);
    }

    // ADMIN olarak O-4'e gişe ekler, adresini döner: /api/plazas/7
    private String createPlaza(String code) throws Exception {
        return createPlaza(O4_PLAZAS, code);
    }

    private String createPlaza(String plazasUrl, String code) throws Exception {
        return mvc.perform(post(plazasUrl).header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"code":"%s","name":"Test Gişesi"}
                                """.formatted(code)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    // ADMIN olarak gişeye şerit ekler, adresini döner: /api/lanes/3
    private String createLane(String plaza, int laneNo, String laneType) throws Exception {
        return mvc.perform(post(plaza + "/lanes").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(laneBody(laneNo, laneType)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    // ADMIN olarak aktif, kapalı sistem bir otoyol ekler, adresini döner: /api/highways/8
    private String createHighway(String code) throws Exception {
        return mvc.perform(post("/api/highways").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"code":"%s","name":"Test Otoyolu","operator":"KGM","tollType":"CLOSED"}
                                """.formatted(code)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    // ADMIN olarak otoyolu, gişeyi ya da şeridi pasife çeker
    private void deactivate(String url) throws Exception {
        mvc.perform(delete(url).header("Authorization", bearer(admin())))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("ADMIN şerit ekler → 201, adresi Location'da, aktif")
    void adminCreates() throws Exception {
        String plaza = createPlaza("T-201");

        mvc.perform(post(plaza + "/lanes").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(laneBody(1, "ENTRY")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/lanes/")))
                .andExpect(jsonPath("$.laneNo", is(1)))
                .andExpect(jsonPath("$.laneType", is("ENTRY")))
                .andExpect(jsonPath("$.active", is(true)));
    }

    @Test
    @DisplayName("USER ve OPERATOR şerit ekleyemez ve kapatamaz → 403")
    void onlyAdminCanWrite() throws Exception {
        String plaza = createPlaza("T-202");
        String lane = createLane(plaza, 1, "ENTRY");

        for (String token : new String[]{user(), operator()}) {
            mvc.perform(post(plaza + "/lanes").header("Authorization", bearer(token))
                            .contentType(MediaType.APPLICATION_JSON).content(laneBody(2, "EXIT")))
                    .andExpect(status().isForbidden());
            mvc.perform(delete(lane).header("Authorization", bearer(token)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("USER şeritleri okuyabilir → 200, token yoksa → 401")
    void readNeedsLogin() throws Exception {
        String plaza = createPlaza("T-203");
        String lane = createLane(plaza, 1, "ENTRY");
        String token = bearer(user());

        mvc.perform(get(plaza + "/lanes").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get(lane).header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get(plaza + "/lanes")).andExpect(status().isUnauthorized());
        mvc.perform(get(lane)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Aynı numara aynı gişede → 409, başka gişede → 201")
    void laneNoIsUniqueWithinPlaza() throws Exception {
        String plaza = createPlaza("T-204");
        String otherPlaza = createPlaza("T-205");
        createLane(plaza, 1, "ENTRY");

        mvc.perform(post(plaza + "/lanes").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(laneBody(1, "EXIT")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.laneNo").isString());
        createLane(otherPlaza, 1, "ENTRY");
    }

    @Test
    @DisplayName("Pasif şeridin numarası tekrar kullanılamaz → 409")
    void passiveLaneKeepsItsNumber() throws Exception {
        String plaza = createPlaza("T-206");
        deactivate(createLane(plaza, 1, "ENTRY"));

        mvc.perform(post(plaza + "/lanes").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(laneBody(1, "ENTRY")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.laneNo").isString());
    }

    @Test
    @DisplayName("Numara 0, boş alan ya da bilinmeyen tip → 400")
    void invalidBodyIsBadRequest() throws Exception {
        String lanes = createPlaza("T-207") + "/lanes";
        String token = bearer(admin());

        mvc.perform(post(lanes).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(laneBody(0, "ENTRY")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.laneNo").isString());
        mvc.perform(post(lanes).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.laneNo").isString())
                .andExpect(jsonPath("$.errors.laneType").isString());
        mvc.perform(post(lanes).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(laneBody(1, "SIDE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Olmayan gişe ya da şerit → 404")
    void unknownPlazaOrLaneIsNotFound() throws Exception {
        String token = bearer(admin());

        mvc.perform(get("/api/plazas/999999/lanes").header("Authorization", token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Gişe bulunamadı")));
        mvc.perform(post("/api/plazas/999999/lanes").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(laneBody(1, "ENTRY")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Gişe bulunamadı")));
        mvc.perform(get("/api/lanes/999999").header("Authorization", token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Şerit bulunamadı")));
        mvc.perform(delete("/api/lanes/999999").header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Pasif gişeye şerit eklenemez → 409")
    void passivePlazaConflicts() throws Exception {
        String plaza = createPlaza("T-208");
        deactivate(plaza);

        mvc.perform(post(plaza + "/lanes").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(laneBody(1, "ENTRY")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Pasif gişeye şerit eklenemez")));
    }

    @Test
    @DisplayName("Otoyol pasifse aktif gişesine de şerit eklenemez → 409")
    void passiveHighwayConflicts() throws Exception {
        String highway = createHighway("T-209");
        String plaza = createPlaza(highway + "/plazas", "T-209");
        deactivate(highway);

        mvc.perform(post(plaza + "/lanes").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content(laneBody(1, "ENTRY")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Pasif otoyolun gişesine şerit eklenemez")));
    }

    @Test
    @DisplayName("Aktif şeridi olan gişe kapanmaz → 409, şerit kapatılınca kapanır → 204")
    void plazaWithActiveLaneCannotBeClosed() throws Exception {
        String plaza = createPlaza("T-210");
        String lane = createLane(plaza, 1, "ENTRY");
        String token = bearer(admin());

        mvc.perform(delete(plaza).header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Aktif şeridi olan gişe kapatılamaz")));
        mvc.perform(get(plaza).header("Authorization", token))
                .andExpect(jsonPath("$.active", is(true)));

        deactivate(lane);
        deactivate(plaza);
    }

    @Test
    @DisplayName("Liste numara sırasıyla gelir; pasif şerit listede yok ama id ile görülür")
    void deleteDeactivates() throws Exception {
        String plaza = createPlaza("T-211");
        createLane(plaza, 3, "EXIT");
        String lane = createLane(plaza, 2, "ENTRY");
        createLane(plaza, 1, "ENTRY");
        String token = bearer(admin());

        mvc.perform(get(plaza + "/lanes").header("Authorization", token))
                .andExpect(jsonPath("$[*].laneNo", contains(1, 2, 3)));
        deactivate(lane);
        mvc.perform(get(plaza + "/lanes").header("Authorization", token))
                .andExpect(jsonPath("$[*].laneNo", contains(1, 3)));
        mvc.perform(get(lane).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(false)));
    }
}
