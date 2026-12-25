package com.yusuf.jwt_demo.highway.plaza;

import com.yusuf.jwt_demo.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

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
        return mvc.perform(post(O4_PLAZAS).header("Authorization", bearer(admin()))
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
}
