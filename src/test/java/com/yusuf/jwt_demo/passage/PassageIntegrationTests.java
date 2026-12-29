package com.yusuf.jwt_demo.passage;

import com.jayway.jsonpath.JsonPath;
import com.yusuf.jwt_demo.IntegrationTestSupport;
import com.yusuf.jwt_demo.tariff.VehicleClass;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Eşleştiriciyi ve geçiş uç noktalarını test eder. Zamanlayıcı testlerde kapalıdır, eşleştirici elle çalıştırılır.
// "Şu kadar önce ulaştı" durumu, received_at sütunu geriye çekilerek kurulur; test beklemez.
@ExtendWith(OutputCaptureExtension.class)
class PassageIntegrationTests extends IntegrationTestSupport {

    private static final String URL = "/api/passages";
    private static final String USER_PLATE = "34A0261";   // V2'deki "user" kullanıcısının plakası
    private static final Instant ENTRY_TIME = Instant.parse("2027-01-15T08:30:00Z");
    private static final Instant EXIT_TIME = Instant.parse("2027-01-15T08:44:00Z");
    private static final Duration LONG_AGO = Duration.ofHours(1);   // bekleme süresi (5 dk) çoktan dolmuş

    @Autowired private PassageMatcher matcher;
    @Autowired private PassageService passageService;
    @Autowired private PassageEventService eventService;
    @Autowired private PassageEventRepository eventRepo;
    @Autowired private ApplicationContext context;
    @Autowired private JdbcTemplate jdbc;

    private long gebzeEntry;
    private long gebzeExit;
    private long izmitEntry;
    private long izmitExit;

    @BeforeEach
    void cleanTablesAndFindLanes() {
        jdbc.update("DELETE FROM passage_events");
        jdbc.update("DELETE FROM passages");
        gebzeEntry = demoLane("GEBZE", 1);
        gebzeExit = demoLane("GEBZE", 3);
        izmitEntry = demoLane("DOGU-IZMIT", 1);
        izmitExit = demoLane("DOGU-IZMIT", 3);
    }

    // V10'daki örnek şerit
    private long demoLane(String plazaCode, int laneNo) {
        return jdbc.queryForObject("""
                SELECT l.id FROM lanes l JOIN plazas p ON p.id = l.plaza_id
                WHERE p.code = ? AND l.lane_no = ?""", Long.class, plazaCode, laneNo);
    }

    // Olayı deftere yazar ve sunucuya "receivedAgo" kadar önce ulaşmış gibi gösterir
    private void event(String plate, VehicleClass vehicleClass, long laneId, Instant eventTime, Duration receivedAgo) {
        UUID uuid = UUID.randomUUID();
        eventService.save(new PassageEventRequestDto(uuid, plate, vehicleClass, laneId, eventTime));
        jdbc.update("UPDATE passage_events SET received_at = NOW() - make_interval(secs => ?) WHERE event_uuid = ?",
                receivedAgo.toSeconds(), uuid);
    }

    private void event(String plate, long laneId, Instant eventTime) {
        event(plate, VehicleClass.CLASS_1, laneId, eventTime, LONG_AGO);
    }

    // Gebze → Doğu İzmit, 14 dakika
    private void journey(String plate) {
        event(plate, gebzeEntry, ENTRY_TIME);
        event(plate, izmitExit, EXIT_TIME);
    }

    private int passageCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM passages", Integer.class);
    }

    // Olayların durumları, olay saati sırasıyla
    private List<String> eventStatuses() {
        return jdbc.queryForList("SELECT status FROM passage_events ORDER BY event_time, id", String.class);
    }

    private ResultActions getAs(String token, String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", bearer(token)));
    }

    @Test
    @DisplayName("Giriş ve çıkış bir geçiş olur, iki olay da MATCHED olur ve geçişi gösterir")
    void normalJourneyIsMatched() throws Exception {
        journey("T-601");

        matcher.run();

        String body = getAs(operator(), URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].plate", is("T-601")))
                .andExpect(jsonPath("$.content[0].vehicleClass", is("CLASS_1")))
                .andExpect(jsonPath("$.content[0].entryLaneId", is((int) gebzeEntry)))
                .andExpect(jsonPath("$.content[0].entryTime", is("2027-01-15T08:30:00Z")))
                .andExpect(jsonPath("$.content[0].exitLaneId", is((int) izmitExit)))
                .andExpect(jsonPath("$.content[0].exitTime", is("2027-01-15T08:44:00Z")))
                .andExpect(jsonPath("$.content[0].amount", is(49.0)))
                .andReturn().getResponse().getContentAsString();
        int passageId = JsonPath.read(body, "$.content[0].id");
        getAs(operator(), "/api/passage-events")
                .andExpect(jsonPath("$.content[*].status", contains("MATCHED", "MATCHED")))
                .andExpect(jsonPath("$.content[*].passageId", contains(passageId, passageId)));
    }

    @Test
    @DisplayName("Giriş bilgisi çıkıştan sonra ulaşırsa: önce çıkış bekler, giriş gelince eşleşir")
    void lateEntryIsMatched() {
        event("T-602", izmitExit, EXIT_TIME);
        matcher.run();
        assertThat(passageCount()).isZero();
        assertThat(eventStatuses()).containsExactly("PENDING");

        event("T-602", VehicleClass.CLASS_1, gebzeEntry, ENTRY_TIME, Duration.ZERO);
        matcher.run();

        assertThat(passageCount()).isEqualTo(1);
        assertThat(eventStatuses()).containsExactly("MATCHED", "MATCHED");
    }

    @Test
    @DisplayName("Ücret araç sınıfının tarifesidir; tarife sonradan değişse de geçişin ücreti değişmez")
    void amountIsCopiedFromTariff() {
        event("T-603", VehicleClass.CLASS_4, gebzeEntry, ENTRY_TIME, LONG_AGO);
        event("T-603", VehicleClass.CLASS_4, izmitExit, EXIT_TIME, LONG_AGO);
        matcher.run();

        String tariff = "vehicle_class = 'CLASS_4' AND entry_plaza_id = (SELECT plaza_id FROM lanes WHERE id = ?)";
        BigDecimal tariffAmount = jdbc.queryForObject(
                "SELECT amount FROM tariffs WHERE " + tariff, BigDecimal.class, gebzeEntry);
        jdbc.update("UPDATE tariffs SET amount = amount + 10 WHERE " + tariff, gebzeEntry);
        try {
            matcher.run();
            assertThat(jdbc.queryForObject("SELECT amount FROM passages", BigDecimal.class))
                    .isEqualByComparingTo(tariffAmount)
                    .isEqualByComparingTo("148.00");
        } finally {
            // Örnek tarifeyi başka testler de okuyor
            jdbc.update("UPDATE tariffs SET amount = ? WHERE " + tariff, tariffAmount, gebzeEntry);
        }
    }

    @Test
    @DisplayName("Çıkış yeni ulaştıysa eşleştirici bekler, süre dolunca eşleştirir")
    void freshExitWaits() {
        event("T-604", gebzeEntry, ENTRY_TIME);
        event("T-604", VehicleClass.CLASS_1, izmitExit, EXIT_TIME, Duration.ofMinutes(4));

        matcher.run();
        assertThat(eventStatuses()).containsExactly("PENDING", "PENDING");

        jdbc.update("UPDATE passage_events SET received_at = received_at - INTERVAL '2 minutes'");
        matcher.run();
        assertThat(eventStatuses()).containsExactly("MATCHED", "MATCHED");
    }

    @Test
    @DisplayName("Tarife yoksa geçiş oluşmaz, olaylar PENDING kalır, uyarı düşer; fiyat girilince eşleşir")
    void missingTariffKeepsEventsPending(CapturedOutput output) {
        // O-4'e tarifesi olmayan yeni bir gişe ve çıkış şeridi
        long plaza = jdbc.queryForObject("""
                INSERT INTO plazas (highway_id, code, name, created_at)
                SELECT id, 'T-605', 'Test Gişesi', NOW() FROM highways WHERE code = 'O-4' RETURNING id""", Long.class);
        long exitLane = jdbc.queryForObject("""
                INSERT INTO lanes (plaza_id, lane_no, lane_type, created_at)
                VALUES (?, 1, 'EXIT', NOW()) RETURNING id""", Long.class, plaza);
        event("T-605", gebzeEntry, ENTRY_TIME);
        event("T-605", exitLane, EXIT_TIME);
        journey("T-606");   // tarifesi olan araç bundan etkilenmemeli

        matcher.run();

        assertThat(jdbc.queryForList("SELECT plate FROM passages", String.class)).containsExactly("T-606");
        assertThat(jdbc.queryForList("SELECT status FROM passage_events WHERE plate = 'T-605'", String.class))
                .containsExactly("PENDING", "PENDING");
        assertThat(output).containsPattern("WARN.*Tarife yok.*T-605.*GEBZE");

        jdbc.update("""
                INSERT INTO tariffs (entry_plaza_id, exit_plaza_id, vehicle_class, amount, created_at)
                SELECT plaza_id, ?, 'CLASS_1', 30, NOW() FROM lanes WHERE id = ?""", plaza, gebzeEntry);
        matcher.run();
        assertThat(jdbc.queryForObject("SELECT amount FROM passages WHERE plate = 'T-605'", BigDecimal.class))
                .isEqualByComparingTo("30");
    }

    @Test
    @DisplayName("24 saat eşleşmeyen olay UNMATCHED olur, süresi dolmayan PENDING kalır")
    void oldEventBecomesUnmatched() {
        event("T-607", VehicleClass.CLASS_1, gebzeEntry, ENTRY_TIME, Duration.ofHours(25));
        event("T-608", VehicleClass.CLASS_1, gebzeEntry, ENTRY_TIME.plusSeconds(60), Duration.ofHours(23));

        matcher.run();

        assertThat(eventStatuses()).containsExactly("UNMATCHED", "PENDING");
        assertThat(passageCount()).isZero();
    }

    @Test
    @DisplayName("Eşleştirici tekrar çalışınca aynı yolculuk ikinci kez yazılmaz")
    void rerunDoesNotDuplicate() {
        journey("T-609");

        matcher.run();
        matcher.run();

        assertThat(passageCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Olaylar bu sırada başkası tarafından eşleştirildiyse yazılan geçiş geri alınır")
    void alreadyMatchedEventsRollBack() {
        journey("T-610");
        List<PassageEvent> events = eventRepo.findForMatching(PassageEventStatus.PENDING);
        matcher.run();   // biz olayları okuduktan sonra eşleştiler

        assertThatThrownBy(() -> passageService.create(events.get(0), events.get(1)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(passageCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Aynı aracın iki yolculuğu ayrı iki geçiş olur, geliş sırası önemsizdir")
    void twoJourneysOfSamePlate() {
        event("T-611", gebzeExit, EXIT_TIME.plusSeconds(7200));   // dönüş çıkışı ilk ulaşan
        event("T-611", izmitExit, EXIT_TIME);
        event("T-611", izmitEntry, ENTRY_TIME.plusSeconds(7200));
        event("T-611", gebzeEntry, ENTRY_TIME);

        matcher.run();

        assertThat(jdbc.queryForList("SELECT exit_lane_id FROM passages ORDER BY exit_time", Long.class))
                .containsExactly(izmitExit, gebzeExit);
        assertThat(jdbc.queryForList("SELECT exit_time - entry_time = INTERVAL '14 minutes' FROM passages", Boolean.class))
                .containsExactly(true, true);
    }

    @Test
    @DisplayName("Farklı plakalar, farklı otoyollar, ya da girişten önceki çıkış eşleşmez")
    void unrelatedEventsAreNotMatched() {
        event("T-612", gebzeEntry, ENTRY_TIME);
        event("T-613", izmitExit, EXIT_TIME);

        long otherPlaza = jdbc.queryForObject("""
                INSERT INTO plazas (highway_id, code, name, created_at)
                SELECT id, 'T-614', 'Test Gişesi', NOW() FROM highways WHERE code = 'O-5' RETURNING id""", Long.class);
        long otherHighwayExit = jdbc.queryForObject("""
                INSERT INTO lanes (plaza_id, lane_no, lane_type, created_at)
                VALUES (?, 1, 'EXIT', NOW()) RETURNING id""", Long.class, otherPlaza);
        event("T-614", gebzeEntry, ENTRY_TIME);
        event("T-614", otherHighwayExit, EXIT_TIME);

        event("T-615", izmitExit, ENTRY_TIME);
        event("T-615", gebzeEntry, EXIT_TIME);

        matcher.run();

        assertThat(passageCount()).isZero();
        assertThat(eventStatuses()).hasSize(6).containsOnly("PENDING");
    }

    @Test
    @DisplayName("Zamanlayıcı testlerde kapalıdır")
    void schedulerIsDisabledInTests() {
        assertThat(context.getBeansOfType(PassageMatcherScheduler.class)).isEmpty();
    }

    @Test
    @DisplayName("USER bütün geçişleri ve tek geçişi göremez → 403, OPERATOR ve ADMIN görür → 200, token yoksa → 401")
    void onlyOperatorAndAdminSeeAll() throws Exception {
        journey(USER_PLATE);
        matcher.run();
        String one = URL + "/" + jdbc.queryForObject("SELECT id FROM passages", Long.class);

        for (String url : new String[]{URL, one}) {
            getAs(operator(), url).andExpect(status().isOk());
            getAs(admin(), url).andExpect(status().isOk());
            getAs(user(), url).andExpect(status().isForbidden());
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
        }
        mvc.perform(get(URL + "/mine")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("/mine yalnızca kullanıcının kendi plakasını döner; plakası olmayana boş liste")
    void mineReturnsOwnPassages() throws Exception {
        journey(USER_PLATE);
        journey("T-616");
        matcher.run();

        getAs(user(), URL + "/mine")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].plate", contains(USER_PLATE)));
        getAs(operator(), URL + "/mine")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    @DisplayName("Olmayan geçiş → 404")
    void unknownPassageIsNotFound() throws Exception {
        getAs(operator(), URL + "/999999")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Geçiş bulunamadı")));
    }

    @Test
    @DisplayName("Liste sayfalıdır, en son çıkan üsttedir; geçersiz sayfa → 400")
    void listIsPagedNewestFirst() throws Exception {
        for (int i = 0; i < 3; i++) {
            event("T-62" + i, gebzeEntry, ENTRY_TIME.plusSeconds(i * 60));
            event("T-62" + i, izmitExit, EXIT_TIME.plusSeconds(i * 60));
        }
        matcher.run();

        getAs(operator(), URL + "?size=2")
                .andExpect(jsonPath("$.content[*].plate", contains("T-622", "T-621")))
                .andExpect(jsonPath("$.page.totalElements", is(3)));
        getAs(operator(), URL + "?size=2&page=1")
                .andExpect(jsonPath("$.content[*].plate", contains("T-620")));
        getAs(operator(), URL + "?size=101").andExpect(status().isBadRequest());
    }
}
