package com.yusuf.jwt_demo;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// V10'daki örnek gişe ağını (O-4: Gebze ve Doğu İzmit) API üzerinden kontrol eder. Yalnızca okur.
// Diğer testler de O-4'e 'T-' kodlu gişeler ekler; bu yüzden kayıtlar koda göre süzülür.
class DemoNetworkIntegrationTests extends IntegrationTestSupport {

    private String getAsUser(String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", bearer(user())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    // Listede bu koda sahip tek kaydın id'si
    private long idByCode(String listUrl, String code) throws Exception {
        List<Number> ids = JsonPath.read(getAsUser(listUrl), "$[?(@.code == '%s')].id".formatted(code));
        if (ids.size() != 1) {
            throw new AssertionError("%s içinde %s kodlu tek kayıt bekleniyordu: %s".formatted(listUrl, code, ids));
        }
        return ids.getFirst().longValue();
    }

    private long plazaId(String code) throws Exception {
        return idByCode("/api/highways/%d/plazas".formatted(idByCode("/api/highways", "O-4")), code);
    }

    @Test
    @DisplayName("O-4'ün gişeleri adlarıyla listelenir")
    void plazasAreListed() throws Exception {
        long o4 = idByCode("/api/highways", "O-4");

        mvc.perform(get("/api/highways/%d/plazas".formatted(o4)).header("Authorization", bearer(user())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'GEBZE')].name", contains("Gebze Gişeleri")))
                .andExpect(jsonPath("$[?(@.code == 'DOGU-IZMIT')].name", contains("Doğu İzmit Gişeleri")));
    }

    @Test
    @DisplayName("Her gişede 2 giriş (1, 2) ve 2 çıkış (3, 4) şeridi var")
    void lanesAreListed() throws Exception {
        for (String code : new String[]{"GEBZE", "DOGU-IZMIT"}) {
            mvc.perform(get("/api/plazas/%d/lanes".formatted(plazaId(code))).header("Authorization", bearer(user())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].laneNo", contains(1, 2, 3, 4)))
                    .andExpect(jsonPath("$[*].laneType", contains("ENTRY", "ENTRY", "EXIT", "EXIT")));
        }
    }

    @Test
    @DisplayName("İki yönde de 6 sınıfın tarifesi var (12 satır), fiyatlar aynı")
    void tariffsAreListed() throws Exception {
        long gebze = plazaId("GEBZE");
        long doguIzmit = plazaId("DOGU-IZMIT");

        for (long[] route : new long[][]{{gebze, doguIzmit}, {doguIzmit, gebze}}) {
            String tariffs = "$[?(@.entryPlazaId == %d && @.exitPlazaId == %d)]".formatted(route[0], route[1]);
            mvc.perform(get("/api/tariffs").header("Authorization", bearer(user())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath(tariffs + ".vehicleClass",
                            contains("CLASS_1", "CLASS_2", "CLASS_3", "CLASS_4", "CLASS_5", "CLASS_6")))
                    .andExpect(jsonPath(tariffs + ".amount",
                            contains(49.0, 56.0, 102.0, 148.0, 168.0, 20.0)));
        }
    }
}
