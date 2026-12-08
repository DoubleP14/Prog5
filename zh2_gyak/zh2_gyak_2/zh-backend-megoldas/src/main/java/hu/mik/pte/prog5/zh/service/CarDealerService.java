package hu.mik.pte.prog5.zh.service;

import hu.mik.pte.prog5.zh.dto.CarDealerDTO;
import hu.mik.pte.prog5.zh.dto.CarDealerSaveDTO;
import hu.mik.pte.prog5.zh.dto.VehicleDTO;
import hu.mik.pte.prog5.zh.entity.CarDealer;
import hu.mik.pte.prog5.zh.entity.Vehicle;
import hu.mik.pte.prog5.zh.mapper.CarDealerMapper;
import hu.mik.pte.prog5.zh.repository.CarDealerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 2. feladat, implementacio. Kifele csak DTO-t fogad es ad vissza, entitast soha.
 * A repositoryt es a mappert az interfeszukon keresztul kapja (konstruktoros injektalas a Lombokkal).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CarDealerService {

    private final CarDealerRepository carDealerRepository;
    private final CarDealerMapper carDealerMapper;

    // 1.
    public List<CarDealerDTO> listAllCarDealers() {
        return this.carDealerMapper.toDtoList(this.carDealerRepository.findAll(Sort.by("id")));
    }

    // 2.
    public CarDealerDTO loadCarDealer(Long id) {
        return this.carDealerMapper.toDto(this.getCarDealer(id));
    }

    // 3. A kereskedes a jarmuveivel egyutt jon letre (cascade)
    @Transactional
    public CarDealerDTO create(CarDealerSaveDTO dto) {
        CarDealer carDealer = this.carDealerMapper.toEntity(dto);
        return this.carDealerMapper.toDto(this.carDealerRepository.save(carDealer));
    }

    /**
     * 4. Szerkesztes. A kapott jarmulistat osszevetjuk a meglevovel:
     *  - ami a meglevok kozul nincs a listaban: torlodik (orphanRemoval)
     *  - aminek van id-je: a meglevo jarmu adatai frissulnek
     *  - aminek nincs id-je: uj jarmu
     */
    @Transactional
    public CarDealerDTO edit(Long id, CarDealerSaveDTO dto) {
        CarDealer carDealer = this.getCarDealer(id);

        // nev, cim
        this.carDealerMapper.updateEntity(dto, carDealer);

        Map<Long, Vehicle> meglevok = carDealer.getVehicles().stream()
                .collect(Collectors.toMap(Vehicle::getId, Function.identity()));

        // Csak a sajat jarmuvet lehet modositani: idegen vagy nem letezo id hiba
        for (VehicleDTO jarmu : dto.getVehicles()) {
            if (jarmu.getId() != null && !meglevok.containsKey(jarmu.getId())) {
                throw new NotFoundException("A(z) " + jarmu.getId() + " azonosítójú jármű nem ehhez a kereskedéshez tartozik.");
            }
        }

        // a) torolt jarmuvek: amelyik meglevo nincs benne a kapott listaban
        Set<Long> megmaradok = dto.getVehicles().stream()
                .map(VehicleDTO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        carDealer.getVehicles().removeIf(vehicle -> !megmaradok.contains(vehicle.getId()));

        for (VehicleDTO jarmu : dto.getVehicles()) {
            if (jarmu.getId() != null) {
                // b) meglevo jarmu: az adatai frissulnek
                this.carDealerMapper.updateEntity(jarmu, meglevok.get(jarmu.getId()));
            } else {
                // c) uj jarmu
                carDealer.getVehicles().add(this.carDealerMapper.toEntity(jarmu));
            }
        }

        // saveAndFlush: az uj jarmuvek id-t kapnak, igy a valaszban mar latszik
        return this.carDealerMapper.toDto(this.carDealerRepository.saveAndFlush(carDealer));
    }

    // 5. Egy jarmu torlese a kereskedesbol. A listabol kiveve az orphanRemoval torli az adatbazisbol is.
    @Transactional
    public void deleteCar(Long id, Long vehicleId) {
        CarDealer carDealer = this.getCarDealer(id);
        boolean torolve = carDealer.getVehicles().removeIf(vehicle -> vehicle.getId().equals(vehicleId));
        if (!torolve) {
            throw new NotFoundException("A(z) " + vehicleId + " azonosítójú jármű nem ennél a kereskedésnél van.");
        }
        this.carDealerRepository.save(carDealer);
    }

    // Letezo kereskedes, kulonben kivetel
    private CarDealer getCarDealer(Long id) {
        return this.carDealerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező kereskedés: " + id));
    }
}
