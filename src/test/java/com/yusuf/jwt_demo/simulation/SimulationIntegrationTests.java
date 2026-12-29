package com.yusuf.jwt_demo.simulation;

import com.yusuf.jwt_demo.IntegrationTestSupport;
import com.yusuf.jwt_demo.highway.plaza.LaneRepository;
import com.yusuf.jwt_demo.passage.PassageMatcher;
import com.yusuf.jwt_demo.tariff.VehicleClass;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Üreteci test eder. Zamanlayıcı testlerde kapalıdır; "şu an" metoda parametre olarak verilir, test beklemez.
// Seçimler rastgele olduğu için tek tek değerler değil, her yolculukta geçerli olması gereken kurallar kontrol edilir.
class SimulationIntegrationTests extends IntegrationTestSupport {

    private static final Instant ENTRY_TIME = Instant.parse("2027-01-15T08:30:00Z");
    private static final Instant EXIT_TIME = Instant.parse("2027-01-15T08:44:00Z");

    // Yolculukları şerit, gişe ve otoyol bilgisiyle birlikte okumak için
    private static final String TRIPS = """
            FROM simulated_trips t
                     JOIN lanes el ON el.id = t.entry_lane_id
                     JOIN plazas ep ON ep.id = el.plaza_id
                     JOIN highways eh ON eh.id = ep.highway_id
                     JOIN lanes xl ON xl.id = t.exit_lane_id
                     JOIN plazas xp ON xp.id = xl.plaza_id
                     JOIN highways xh ON xh.id = xp.highway_id
            """;

    @Autowired private TripGenerator generator;
    @Autowired private SimulatedTripService tripService;
    @Autowired private SimulatedTripRepository tripRepo;
    @Autowired private LaneRepository laneRepo;
    @Autowired private PassageMatcher matcher;
    @Autowired private ApplicationContext context;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach   // veritabanı diğer test sınıflarıyla ortaktır, arkada satır bırakılmaz
    void cleanTables() {
        jdbc.update("DELETE FROM simulated_trips");
        jdbc.update("DELETE FROM passage_events");
        jdbc.update("DELETE FROM passages");
    }

    // Saatleri belli bir yolculuk: Gebze → Doğu İzmit, 14 dakika
    private SimulatedTrip trip(String plate, Instant entrySendAt) {
        SimulatedTrip trip = new SimulatedTrip();
        trip.setPlate(plate);
        trip.setVehicleClass(VehicleClass.CLASS_1);
        trip.setEntryLane(laneRepo.getReferenceById(demoLane("GEBZE", 1)));
        trip.setEntryTime(ENTRY_TIME);
        trip.setEntrySendAt(entrySendAt);
        trip.setEntryEventUuid(UUID.randomUUID());
        trip.setExitLane(laneRepo.getReferenceById(demoLane("DOGU-IZMIT", 3)));
        trip.setExitTime(EXIT_TIME);
        trip.setExitEventUuid(UUID.randomUUID());
        return tripRepo.save(trip);
    }

    // V10'daki örnek şerit
    private long demoLane(String plazaCode, int laneNo) {
        return jdbc.queryForObject("""
                SELECT l.id FROM lanes l
                         JOIN plazas p ON p.id = l.plaza_id
                         JOIN highways h ON h.id = p.highway_id
                WHERE h.code = 'O-4' AND p.code = ? AND l.lane_no = ?""", Long.class, plazaCode, laneNo);
    }

    private int count(String fromAndWhere) {
        return jdbc.queryForObject("SELECT COUNT(*) " + fromAndWhere, Integer.class);
    }

    // Defterdeki olayların şerit tipleri, deftere yazılma sırasıyla
    private List<String> sentEvents() {
        return jdbc.queryForList("""
                SELECT l.lane_type FROM passage_events e JOIN lanes l ON l.id = e.lane_id
                ORDER BY e.id""", String.class);
    }

    @Test
    @DisplayName("Planlanan her yolculuk kurallara uyar: iki farklı gişe, aynı otoyol, 10-20 dakika, geç giriş 1-10 dakika")
    void plannedTripsFollowTheRules() {
        tripService.planTrips(500, ENTRY_TIME);

        assertThat(count("FROM simulated_trips")).isEqualTo(500);
        assertThat(count("FROM passage_events")).as("plan tek başına deftere yazmaz").isZero();

        assertThat(count(TRIPS + """
                WHERE el.lane_type = 'ENTRY' AND xl.lane_type = 'EXIT'
                  AND ep.id <> xp.id AND eh.id = xh.id""")).isEqualTo(500);
        assertThat(count("""
                FROM simulated_trips
                WHERE exit_time - entry_time BETWEEN INTERVAL '10 minutes' AND INTERVAL '20 minutes'
                  AND plate ~ '^34[A-Z]{3}[0-9]{3}$'""")).isEqualTo(500);
        assertThat(jdbc.queryForObject("""
                SELECT MIN(entry_time) >= ?::timestamptz
                   AND MAX(entry_time) <= ?::timestamptz + INTERVAL '10 seconds'
                FROM simulated_trips""", Boolean.class, ENTRY_TIME.toString(), ENTRY_TIME.toString())).isTrue();

        // Oranlar rastgele olduğu için geniş aralık: beklenen %10, 500 araçta 50
        int late = count("FROM simulated_trips WHERE entry_send_at > entry_time");
        assertThat(late).isBetween(15, 100);
        assertThat(count("""
                FROM simulated_trips
                WHERE entry_send_at - exit_time BETWEEN INTERVAL '1 minute' AND INTERVAL '10 minutes'"""))
                .isEqualTo(late);
        assertThat(count("FROM simulated_trips WHERE vehicle_class = 'CLASS_1'"))
                .as("çoğunluk otomobil").isGreaterThan(250);
    }

    @ParameterizedTest(name = "pasif {0}")
    @DisplayName("Otoyol, gişe ya da şeritten biri pasifse o şerit seçilmez")
    @CsvSource(delimiter = '|', textBlock = """
            lanes    | id = (SELECT l.id FROM lanes l JOIN plazas p ON p.id = l.plaza_id WHERE p.code = 'GEBZE' AND l.lane_no = 1)
            plazas   | code = 'GEBZE'
            highways | code = 'O-4'
            """)
    void inactiveLaneIsNotUsed(String table, String where) {
        jdbc.update("UPDATE " + table + " SET active = FALSE WHERE " + where);
        try {
            tripService.planTrips(50, ENTRY_TIME);

            assertThat(count(TRIPS + """
                    WHERE NOT (el.active AND ep.active AND eh.active AND xl.active AND xp.active AND xh.active)"""))
                    .isZero();
            if (table.equals("lanes")) {   // tek şerit kapanınca gişe öbür şeritle çalışmaya devam eder
                assertThat(count("FROM simulated_trips")).isEqualTo(50);
            }
        } finally {
            jdbc.update("UPDATE " + table + " SET active = TRUE WHERE " + where);
        }
    }

    @Test
    @DisplayName("Olaylar zamanı gelince gönderilir: önce giriş, araç çıkınca çıkış")
    void eventsAreSentWhenDue() {
        trip("T-701", ENTRY_TIME);

        tripService.sendDueEvents(ENTRY_TIME.minusSeconds(1));
        assertThat(sentEvents()).isEmpty();

        tripService.sendDueEvents(ENTRY_TIME);
        tripService.sendDueEvents(EXIT_TIME.minusSeconds(1));
        assertThat(sentEvents()).containsExactly("ENTRY");

        tripService.sendDueEvents(EXIT_TIME);
        assertThat(sentEvents()).containsExactly("ENTRY", "EXIT");
        assertThat(jdbc.queryForList("SELECT event_time FROM passage_events ORDER BY id", Timestamp.class))
                .extracting(Timestamp::toInstant).containsExactly(ENTRY_TIME, EXIT_TIME);
    }

    @Test
    @DisplayName("Geç gönderilen giriş çıkıştan sonra ulaşır ve yine eşleşir")
    void lateEntryIsMatched() {
        trip("T-702", EXIT_TIME.plus(Duration.ofMinutes(8)));

        tripService.sendDueEvents(EXIT_TIME);
        assertThat(sentEvents()).containsExactly("EXIT");

        tripService.sendDueEvents(EXIT_TIME.plus(Duration.ofMinutes(8)));
        assertThat(sentEvents()).containsExactly("EXIT", "ENTRY");

        // Eşleştirici çıkış ulaştıktan sonra 5 dakika bekler; beklemek yerine ulaşma anı geriye çekilir
        jdbc.update("UPDATE passage_events SET received_at = received_at - INTERVAL '6 minutes'");
        matcher.run();
        assertThat(jdbc.queryForList("SELECT plate FROM passages", String.class)).containsExactly("T-702");
    }

    @Test
    @DisplayName("Uygulama uzun süre kapalı kaldıysa biriken olaylar gerçek saatleriyle gönderilir")
    void overdueEventsAreSentTogether() {
        trip("T-703", ENTRY_TIME);

        tripService.sendDueEvents(EXIT_TIME.plus(Duration.ofHours(3)));

        assertThat(sentEvents()).containsExactly("ENTRY", "EXIT");
        assertThat(count("FROM passage_events WHERE event_time > '" + EXIT_TIME + "'")).isZero();
    }

    @Test
    @DisplayName("Aynı olay yeniden gönderilirse deftere ikinci kez yazılmaz")
    void resentEventIsIgnored() {
        trip("T-704", ENTRY_TIME);
        tripService.sendDueEvents(EXIT_TIME);
        tripService.sendDueEvents(EXIT_TIME);
        assertThat(sentEvents()).hasSize(2);

        // "Gönderildi" bilgisi kaybolmuş gibi: üreteç yeniden gönderir, defter kimlikten kopyayı tanır
        jdbc.update("UPDATE simulated_trips SET entry_sent = FALSE, exit_sent = FALSE");
        tripService.sendDueEvents(EXIT_TIME);
        assertThat(sentEvents()).hasSize(2);
        assertThat(count("FROM simulated_trips WHERE entry_sent AND exit_sent")).isEqualTo(1);
    }

    @Test
    @DisplayName("Yolculuğu bitmemiş plaka meşguldür: ikinci yolculuğu planlanamaz, bitince planlanır")
    void openPlateIsBusy() {
        trip("T-705", ENTRY_TIME);
        assertThat(tripRepo.hasOpenTrip("T-705")).isTrue();
        assertThatThrownBy(() -> trip("T-705", ENTRY_TIME)).isInstanceOf(DataIntegrityViolationException.class);

        tripService.sendDueEvents(ENTRY_TIME);   // araç şimdi içeride
        assertThat(tripRepo.hasOpenTrip("T-705")).isTrue();

        tripService.sendDueEvents(EXIT_TIME);
        assertThat(tripRepo.hasOpenTrip("T-705")).isFalse();
        trip("T-705", ENTRY_TIME);
    }

    @Test
    @DisplayName("Üreteç her çalışmada 0-3 araç yola çıkarır")
    void eachRunAddsUpToThreeVehicles() {
        int total = 0;
        for (int i = 0; i < 30; i++) {
            generator.run();
            int newTotal = count("FROM simulated_trips");
            assertThat(newTotal - total).isBetween(0, 3);
            total = newTotal;
        }
        assertThat(total).isPositive();
    }

    @Test
    @DisplayName("Zamanlayıcı testlerde kapalıdır")
    void schedulerIsDisabledInTests() {
        assertThat(context.getBeansOfType(TripGeneratorScheduler.class)).isEmpty();
    }
}
