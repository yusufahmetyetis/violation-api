package com.yusuf.jwt_demo.tariff;

import com.jayway.jsonpath.JsonPath;
import com.yusuf.jwt_demo.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tarife uç noktalarını uçtan uca test eder. Her test kendi gişelerini açar, kodlar 'T-3' ile başlar.
class TariffIntegrationTests extends IntegrationTestSupport {

    // V6'daki demo otoyol: O-4, aktif ve kapalı sistem
    private static final String O4 = "/api/highways/2";

    private static String tariffBody(long entryPlazaId, long exitPlazaId, String vehicleClass, String amount) {
        return """
                {"entryPlazaId":%d,"exitPlazaId":%d,"vehicleClass":"%s","amount":%s}
                """.formatted(entryPlazaId, exitPlazaId, vehicleClass, amount);
    }

    private static String amountBody(String amount) {
        return "{\"amount\":%s}".formatted(amount);
    }

    private ResultActions postTariff(String token, String body) throws Exception {
        return mvc.perform(post("/api/tariffs").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putAmount(String token, String tariffUrl, String body) throws Exception {
        return mvc.perform(put(tariffUrl).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    // ADMIN olarak otoyola gişe ekler, id'sini döner
    private long createPlaza(String highwayUrl, String code) throws Exception {
        String body = mvc.perform(post(highwayUrl + "/plazas").header("Authorization", bearer(admin()))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"code":"%s","name":"Test Gişesi"}
                                """.formatted(code)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(body, "$.id").longValue();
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

    // ADMIN olarak 49 TL'lik CLASS_1 tarifesi ekler, adresini döner: /api/tariffs/5
    private String createTariff(long entry, long exit) throws Exception {
        return postTariff(admin(), tariffBody(entry, exit, "CLASS_1", "49.00"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    // ADMIN olarak otoyolu ya da gişeyi pasife çeker
    private void deactivate(String url) throws Exception {
        mvc.perform(delete(url).header("Authorization", bearer(admin())))
                .andExpect(status().isNoContent());
    }

    // Listede yalnızca bu giriş gişesinin tutarları (başka testlerin tarifeleri karışmasın)
    private static String amountsFrom(long entry) {
        return "$[?(@.entryPlazaId == %d)].amount".formatted(entry);
    }

    @Test
    @DisplayName("ADMIN tarife ekler → 201, adresi Location'da")
    void adminCreates() throws Exception {
        long entry = createPlaza(O4, "T-301");
        long exit = createPlaza(O4, "T-302");

        postTariff(admin(), tariffBody(entry, exit, "CLASS_1", "49.50"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/tariffs/")))
                .andExpect(jsonPath("$.entryPlazaId", is((int) entry)))
                .andExpect(jsonPath("$.exitPlazaId", is((int) exit)))
                .andExpect(jsonPath("$.vehicleClass", is("CLASS_1")))
                .andExpect(jsonPath("$.amount", is(49.5)));
    }

    @Test
    @DisplayName("Ters yön ve başka sınıf ayrı tarifedir → 201, aynısı tekrar → 409")
    void routeAndClassAreUniqueTogether() throws Exception {
        long entry = createPlaza(O4, "T-303");
        long exit = createPlaza(O4, "T-304");
        createTariff(entry, exit);

        postTariff(admin(), tariffBody(exit, entry, "CLASS_1", "49.00")).andExpect(status().isCreated());
        postTariff(admin(), tariffBody(entry, exit, "CLASS_2", "56.00")).andExpect(status().isCreated());
        // Tutar farklı olsa da aynı tarife sayılır
        postTariff(admin(), tariffBody(entry, exit, "CLASS_1", "99.00"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Bu giriş, çıkış ve araç sınıfı için zaten tarife var")));
    }

    @Test
    @DisplayName("USER ve OPERATOR tarife ekleyemez ve değiştiremez → 403")
    void onlyAdminCanWrite() throws Exception {
        long entry = createPlaza(O4, "T-305");
        long exit = createPlaza(O4, "T-306");
        String tariff = createTariff(entry, exit);

        for (String token : new String[]{user(), operator()}) {
            postTariff(token, tariffBody(exit, entry, "CLASS_1", "49.00")).andExpect(status().isForbidden());
            putAmount(token, tariff, amountBody("1.00")).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("USER tarifeleri okuyabilir → 200, token yoksa → 401")
    void everythingNeedsLogin() throws Exception {
        mvc.perform(get("/api/tariffs").header("Authorization", bearer(user()))).andExpect(status().isOk());

        mvc.perform(get("/api/tariffs")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/tariffs").contentType(MediaType.APPLICATION_JSON)
                .content(tariffBody(1, 2, "CLASS_1", "49.00"))).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/tariffs/1").contentType(MediaType.APPLICATION_JSON)
                .content(amountBody("49.00"))).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Liste araç sınıfı sırasıyla gelir")
    void listIsOrdered() throws Exception {
        long entry = createPlaza(O4, "T-307");
        long exit = createPlaza(O4, "T-308");
        postTariff(admin(), tariffBody(entry, exit, "CLASS_6", "20.00")).andExpect(status().isCreated());
        postTariff(admin(), tariffBody(entry, exit, "CLASS_1", "49.00")).andExpect(status().isCreated());
        postTariff(admin(), tariffBody(entry, exit, "CLASS_3", "102.00")).andExpect(status().isCreated());

        mvc.perform(get("/api/tariffs").header("Authorization", bearer(user())))
                .andExpect(status().isOk())
                .andExpect(jsonPath(amountsFrom(entry), contains(49.0, 102.0, 20.0)));
    }

    @Test
    @DisplayName("PUT yalnızca tutarı değiştirir, gövdedeki diğer alanlar yok sayılır → 200")
    void updateChangesOnlyAmount() throws Exception {
        long entry = createPlaza(O4, "T-309");
        long exit = createPlaza(O4, "T-310");
        String tariff = createTariff(entry, exit);

        putAmount(admin(), tariff, tariffBody(exit, entry, "CLASS_5", "56.50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entryPlazaId", is((int) entry)))
                .andExpect(jsonPath("$.exitPlazaId", is((int) exit)))
                .andExpect(jsonPath("$.vehicleClass", is("CLASS_1")))
                .andExpect(jsonPath("$.amount", is(56.5)));
        // Cevap yetmez: yeni tutar veritabanına da yazılmış olmalı
        mvc.perform(get("/api/tariffs").header("Authorization", bearer(admin())))
                .andExpect(jsonPath(amountsFrom(entry), contains(56.5)));
    }

    @Test
    @DisplayName("Tutar negatif, üç ondalıklı ya da çok büyükse → 400, yuvarlanmaz; 0 geçerli")
    void amountIsValidated() throws Exception {
        long entry = createPlaza(O4, "T-311");
        long exit = createPlaza(O4, "T-312");
        String tariff = createTariff(entry, exit);

        for (String amount : new String[]{"-1", "49.999", "123456789", "null"}) {
            postTariff(admin(), tariffBody(exit, entry, "CLASS_1", amount))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.amount").isString());
            putAmount(admin(), tariff, amountBody(amount))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.amount").isString());
        }
        putAmount(admin(), tariff, amountBody("0")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Boş alan ya da bilinmeyen araç sınıfı → 400")
    void invalidBodyIsBadRequest() throws Exception {
        postTariff(admin(), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.entryPlazaId").isString())
                .andExpect(jsonPath("$.errors.exitPlazaId").isString())
                .andExpect(jsonPath("$.errors.vehicleClass").isString())
                .andExpect(jsonPath("$.errors.amount").isString());
        postTariff(admin(), tariffBody(1, 2, "CLASS_7", "49.00")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Olmayan gişe ya da tarife → 404")
    void unknownPlazaOrTariffIsNotFound() throws Exception {
        long plaza = createPlaza(O4, "T-313");

        postTariff(admin(), tariffBody(999999, plaza, "CLASS_1", "49.00"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Giriş gişesi bulunamadı")));
        postTariff(admin(), tariffBody(plaza, 999999, "CLASS_1", "49.00"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Çıkış gişesi bulunamadı")));
        putAmount(admin(), "/api/tariffs/999999", amountBody("49.00"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Tarife bulunamadı")));
    }

    @Test
    @DisplayName("Giriş ve çıkış aynı gişe ya da farklı otoyollarda → 409")
    void invalidRouteConflicts() throws Exception {
        long plaza = createPlaza(O4, "T-314");
        long otherHighwayPlaza = createPlaza(createHighway("T-315"), "T-315");

        postTariff(admin(), tariffBody(plaza, plaza, "CLASS_1", "49.00"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Giriş ve çıkış gişesi aynı olamaz")));
        postTariff(admin(), tariffBody(plaza, otherHighwayPlaza, "CLASS_1", "49.00"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Giriş ve çıkış gişesi aynı otoyolda olmalı")));
    }

    @Test
    @DisplayName("Pasif gişeye iki yönde de tarife eklenemez → 409, var olan tarife güncellenir → 200")
    void passivePlazaConflicts() throws Exception {
        long active = createPlaza(O4, "T-316");
        long passive = createPlaza(O4, "T-317");
        String tariff = createTariff(active, passive);
        deactivate("/api/plazas/" + passive);

        postTariff(admin(), tariffBody(active, passive, "CLASS_2", "56.00"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Pasif gişeye tarife eklenemez")));
        postTariff(admin(), tariffBody(passive, active, "CLASS_1", "49.00"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Pasif gişeye tarife eklenemez")));

        putAmount(admin(), tariff, amountBody("60.00")).andExpect(status().isOk());
        mvc.perform(get("/api/tariffs").header("Authorization", bearer(user())))
                .andExpect(jsonPath(amountsFrom(active), contains(60.0)));
    }

    @Test
    @DisplayName("Otoyol pasifse aktif gişelerine de tarife eklenemez → 409")
    void passiveHighwayConflicts() throws Exception {
        String highway = createHighway("T-318");
        long entry = createPlaza(highway, "T-318");
        long exit = createPlaza(highway, "T-319");
        deactivate(highway);

        postTariff(admin(), tariffBody(entry, exit, "CLASS_1", "49.00"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Pasif otoyolun gişelerine tarife eklenemez")));
    }
}
