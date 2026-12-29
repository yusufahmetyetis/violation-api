package com.yusuf.jwt_demo.tariff;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TariffRepository extends JpaRepository<Tariff, Long> {

    // POST: bu yönde bu sınıf için fiyat var mı? Ters yön ayrı tarifedir, sayılmaz.
    boolean existsByEntryPlazaIdAndExitPlazaIdAndVehicleClass(Long entryPlazaId, Long exitPlazaId,
                                                              VehicleClass vehicleClass);

    // Eşleştirici: yolculuğun ücreti
    Optional<Tariff> findByEntryPlazaIdAndExitPlazaIdAndVehicleClass(Long entryPlazaId, Long exitPlazaId,
                                                                     VehicleClass vehicleClass);

    // GET listesi: aynı gişe çiftinin sınıfları alt alta gelsin
    List<Tariff> findAllByOrderByEntryPlazaIdAscExitPlazaIdAscVehicleClassAsc();
}
