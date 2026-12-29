package com.yusuf.jwt_demo.passage;

import com.yusuf.jwt_demo.IntegrationTestSupport;
import com.yusuf.jwt_demo.tariff.VehicleClass;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Olay defterini test eder. Olay yazan uç nokta olmadığı için kayıtlar service ile eklenir.
class PassageEventIntegrationTests extends IntegrationTestSupport {

    private static final String URL = "/api/passage-events";
    private static final Instant JANUARY = Instant.parse("2027-01-15T08:30:00Z");

    @Autowired private PassageEventService service;
    @Autowired private JdbcTemplate jdbc;

    private Long laneId;

    @BeforeEach
    void cleanTableAndFindLane() {
        jdbc.update("DELETE FROM passage_events");
        laneId = jdbc.queryForObject("""
                SELECT l.id FROM lanes l JOIN plazas p ON p.id = l.plaza_id
                WHERE p.code = 'GEBZE' AND l.lane_no = 1""", Long.class);   // V10'daki örnek şerit
    }

    private boolean save(UUID uuid, String plate, Instant eventTime) {
        return service.save(new PassageEventRequestDto(uuid, plate, VehicleClass.CLASS_1, laneId, eventTime));
    }

    private void save(String plate, Instant eventTime) {
        assertThat(save(UUID.randomUUID(), plate, eventTime)).isTrue();
    }

    private int rowCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM passage_events", Integer.class);
    }

    private ResultActions getEvents(String token, String query) throws Exception {
        return mvc.perform(get(URL + query).header("Authorization", bearer(token)));
    }

    // Son iki satır: UTC sınırının iki yanı. Sınır yerel saatle yazılsaydı 3 saat kayardı.
    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            "2026-12-01T00:00:00Z, passage_events_2026_12",
            "2027-01-15T08:30:00Z, passage_events_2027_01",
            "2027-12-31T23:59:59Z, passage_events_2027_12",
            "2026-11-30T23:59:59Z, passage_events_default",
            "2028-01-01T00:00:00Z, passage_events_default",
            "2027-01-31T23:59:59Z, passage_events_2027_01",
            "2027-02-01T00:00:00Z, passage_events_2027_02",
    })
    @DisplayName("Olay kendi ayının parçasına, parçası yoksa DEFAULT'a düşer")
    void eventGoesToItsPartition(Instant eventTime, String expectedPartition) {
        save("T-501", eventTime);

        // tableoid: satırın gerçekte durduğu parça
        assertThat(jdbc.queryForObject("SELECT tableoid::regclass::text FROM passage_events", String.class))
                .isEqualTo(expectedPartition);
    }

    @Test
    @DisplayName("Aynı olay ikinci kez gelirse yok sayılır, ilk kayıt değişmez")
    void duplicateIsIgnored() {
        UUID uuid = UUID.randomUUID();

        assertThat(save(uuid, "T-502", JANUARY)).isTrue();
        assertThat(save(uuid, "T-503", JANUARY)).isFalse();

        assertThat(rowCount()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT plate FROM passage_events", String.class)).isEqualTo("T-502");
    }

    @Test
    @DisplayName("DEFAULT parçada da aynı olay iki kez yazılmaz")
    void duplicateIsIgnoredInDefaultPartition() {
        UUID uuid = UUID.randomUUID();
        Instant farFuture = Instant.parse("2030-06-01T10:00:00Z");

        assertThat(save(uuid, "T-504", farFuture)).isTrue();
        assertThat(save(uuid, "T-504", farFuture)).isFalse();

        assertThat(rowCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Olmayan şeridin olayı kopya sanılıp yutulmaz, hata verir")
    void unknownLaneFails() {
        laneId = 999999L;

        assertThatThrownBy(() -> save(UUID.randomUUID(), "T-505", JANUARY))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Yeni olay PENDING başlar, plakası normalize edilir")
    void newEventIsPendingWithNormalizedPlate() throws Exception {
        save(" t- 506 ", JANUARY);

        getEvents(admin(), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].plate", is("T-506")))
                .andExpect(jsonPath("$.content[0].status", is("PENDING")))
                .andExpect(jsonPath("$.content[0].vehicleClass", is("CLASS_1")))
                .andExpect(jsonPath("$.content[0].laneId", is(laneId.intValue())))
                .andExpect(jsonPath("$.content[0].eventTime", is("2027-01-15T08:30:00Z")))
                .andExpect(jsonPath("$.content[0].receivedAt").isString());
    }

    @Test
    @DisplayName("OPERATOR ve ADMIN listeyi görür → 200, USER → 403, token yoksa → 401")
    void onlyOperatorAndAdminCanList() throws Exception {
        getEvents(operator(), "").andExpect(status().isOk());
        getEvents(admin(), "").andExpect(status().isOk());
        getEvents(user(), "").andExpect(status().isForbidden());
        getEvents(user(), "?status=PENDING").andExpect(status().isForbidden());
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("status verilirse yalnızca o durumdaki olaylar gelir")
    void listIsFilteredByStatus() throws Exception {
        save("T-507", JANUARY);
        save("T-508", JANUARY);
        jdbc.update("UPDATE passage_events SET status = 'UNMATCHED' WHERE plate = 'T-508'");

        getEvents(operator(), "?status=PENDING").andExpect(jsonPath("$.content[*].plate", contains("T-507")));
        getEvents(operator(), "?status=UNMATCHED").andExpect(jsonPath("$.content[*].plate", contains("T-508")));
        getEvents(operator(), "").andExpect(jsonPath("$.page.totalElements", is(2)));
    }

    @Test
    @DisplayName("Liste sayfalıdır ve en yeni olay üsttedir, ekleme sırası önemsizdir")
    void listIsPagedNewestFirst() throws Exception {
        save("T-510", JANUARY.plusSeconds(60));
        save("T-509", JANUARY);
        save("T-511", JANUARY.plusSeconds(120));

        getEvents(operator(), "?size=2")
                .andExpect(jsonPath("$.content[*].plate", contains("T-511", "T-510")))
                .andExpect(jsonPath("$.page.totalElements", is(3)))
                .andExpect(jsonPath("$.page.totalPages", is(2)));
        getEvents(operator(), "?size=2&page=1")
                .andExpect(jsonPath("$.content[*].plate", contains("T-509")));
    }

    @Test
    @DisplayName("Bilinmeyen durum ya da geçersiz sayfa bilgisi → 400")
    void invalidParametersAreBadRequest() throws Exception {
        for (String query : new String[]{"?status=YOK", "?page=-1", "?size=0", "?size=101"}) {
            getEvents(operator(), query)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").isString());
        }
    }
}
