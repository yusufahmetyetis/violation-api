package com.yusuf.jwt_demo.simulation;

import com.yusuf.jwt_demo.highway.plaza.Lane;
import com.yusuf.jwt_demo.highway.plaza.LaneRepository;
import com.yusuf.jwt_demo.highway.plaza.LaneType;
import com.yusuf.jwt_demo.passage.PassageEventRequestDto;
import com.yusuf.jwt_demo.passage.PassageEventService;
import com.yusuf.jwt_demo.tariff.VehicleClass;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

// Simülasyonun kuralları: yolculuğu planlar, zamanı gelen olayı olay defterine gönderir.
// Defterin tablosuna doğrudan yazmaz; gerçek bir gişe cihazı gibi PassageEventService'e bildirir.
@Slf4j
@Service
@RequiredArgsConstructor
public class SimulatedTripService {

    // Türk plakalarında kullanılan harfler (Q, W, X ve Ç, Ğ, İ, Ö, Ş, Ü yok)
    private static final String PLATE_LETTERS = "ABCDEFGHIJKLMNOPRSTUVYZ";

    private final SimulatedTripRepository tripRepo;
    private final LaneRepository laneRepo;
    private final PassageEventService eventService;
    private final SimulationProperties properties;

    // Olayı yazmak ve "gönderildi" işaretlemek tek transaction'dadır: uygulama arada kapanırsa ikisi de geri alınır,
    // olay sonraki açılışta aynı kimlik ve saatle yeniden gönderilir.
    @Transactional
    public void sendDueEvents(Instant now) {
        for (SimulatedTrip trip : tripRepo.findDue(now)) {
            if (!trip.isEntrySent() && !trip.getEntrySendAt().isAfter(now)) {
                send(trip, trip.getEntryEventUuid(), trip.getEntryLane(), trip.getEntryTime());
                trip.setEntrySent(true);   // save() gerekmez: transaction biterken Hibernate değişikliği yazar
            }
            if (!trip.isExitSent() && !trip.getExitTime().isAfter(now)) {
                send(trip, trip.getExitEventUuid(), trip.getExitLane(), trip.getExitTime());
                trip.setExitSent(true);
            }
        }
    }

    private void send(SimulatedTrip trip, UUID eventUuid, Lane lane, Instant eventTime) {
        eventService.save(new PassageEventRequestDto(
                eventUuid, trip.getPlate(), trip.getVehicleClass(), lane.getId(), eventTime));
    }

    @Transactional
    public void planTrips(int count, Instant now) {
        List<Route> routes = findRoutes();
        if (routes.isEmpty()) {
            log.warn("Yolculuk planlanamadı: aynı otoyolda aktif giriş ve çıkış şeridi olan iki gişe yok");
            return;
        }
        for (int i = 0; i < count; i++) {
            Route route = routes.get(ThreadLocalRandom.current().nextInt(routes.size()));
            tripRepo.save(newTrip(route, now));
        }
    }

    // Aracın izleyebileceği bütün yollar: aynı otoyolun iki farklı gişesi arasındaki giriş ve çıkış şeritleri
    private List<Route> findRoutes() {
        List<Lane> lanes = laneRepo.findUsableForPassage();
        List<Route> routes = new ArrayList<>();
        for (Lane entry : lanes) {
            for (Lane exit : lanes) {
                if (isRoute(entry, exit)) {
                    routes.add(new Route(entry, exit));
                }
            }
        }
        return routes;
    }

    private static boolean isRoute(Lane entry, Lane exit) {
        return entry.getLaneType() == LaneType.ENTRY
                && exit.getLaneType() == LaneType.EXIT
                && !entry.getPlaza().getId().equals(exit.getPlaza().getId())
                && entry.getPlaza().getHighway().getId().equals(exit.getPlaza().getHighway().getId());
    }

    private SimulatedTrip newTrip(Route route, Instant now) {
        // Giriş, sonraki çalışmaya kadarki rastgele bir andır; yoksa bütün araçlar aynı saniyede girerdi
        Instant entryTime = now.plus(randomBetween(Duration.ZERO, properties.interval()));
        Instant exitTime = entryTime.plus(randomBetween(properties.travelTimeMin(), properties.travelTimeMax()));

        SimulatedTrip trip = new SimulatedTrip();
        trip.setPlate(randomFreePlate());
        trip.setVehicleClass(randomVehicleClass());
        trip.setEntryLane(route.entry());
        trip.setEntryTime(entryTime);
        trip.setEntrySendAt(entrySendAt(entryTime, exitTime));
        trip.setEntryEventUuid(UUID.randomUUID());
        trip.setExitLane(route.exit());
        trip.setExitTime(exitTime);
        trip.setExitEventUuid(UUID.randomUUID());
        return trip;
    }

    // Çoğu araçta giriş hemen gönderilir. Bir kısmında cihazın bağlantısı kopmuş gibi, çıkıştan sonra gönderilir.
    private Instant entrySendAt(Instant entryTime, Instant exitTime) {
        boolean late = ThreadLocalRandom.current().nextDouble() < properties.lateEntryRatio();
        return late
                ? exitTime.plus(randomBetween(properties.lateEntryDelayMin(), properties.lateEntryDelayMax()))
                : entryTime;
    }

    // Aynı araç iki yerde birden olamaz: yolculuğu bitmemiş plaka yeniden seçilmez
    private String randomFreePlate() {
        String plate;
        do {
            plate = randomPlate();
        } while (tripRepo.hasOpenTrip(plate));
        return plate;
    }

    // 34ABC123 biçiminde
    private static String randomPlate() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        StringBuilder plate = new StringBuilder("34");
        for (int i = 0; i < 3; i++) {
            plate.append(PLATE_LETTERS.charAt(random.nextInt(PLATE_LETTERS.length())));
        }
        return plate.append(random.nextInt(100, 1000)).toString();
    }

    // Ağırlığı büyük olan sınıf daha sık çıkar. Ağırlıklar uç uca eklenir, rastgele sayı hangisinin payına düşerse o seçilir.
    private VehicleClass randomVehicleClass() {
        Map<VehicleClass, Integer> weights = properties.vehicleClassWeights();
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        int remaining = ThreadLocalRandom.current().nextInt(total);
        for (Map.Entry<VehicleClass, Integer> weight : weights.entrySet()) {
            remaining -= weight.getValue();
            if (remaining < 0) {
                return weight.getKey();
            }
        }
        throw new IllegalStateException("Araç sınıfı seçilemedi: " + weights);   // ağırlıklar negatif değilse olmaz
    }

    // İki uç da dahildir
    private static Duration randomBetween(Duration min, Duration max) {
        return Duration.ofMillis(ThreadLocalRandom.current().nextLong(min.toMillis(), max.toMillis() + 1));
    }

    private record Route(Lane entry, Lane exit) {
    }
}
