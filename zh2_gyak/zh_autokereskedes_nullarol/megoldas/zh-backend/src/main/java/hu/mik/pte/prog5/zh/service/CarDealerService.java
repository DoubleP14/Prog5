package hu.mik.pte.prog5.zh.service;

import hu.mik.pte.prog5.zh.dto.CarDealerDTO;
import hu.mik.pte.prog5.zh.dto.CarDealerSaveDTO;
import hu.mik.pte.prog5.zh.dto.VehicleDTO;
import hu.mik.pte.prog5.zh.entity.CarDealer;
import hu.mik.pte.prog5.zh.entity.Vehicle;
import hu.mik.pte.prog5.zh.repository.CarDealerRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CarDealerService {

    private final CarDealerRepository carDealerRepository;

    public CarDealerService(CarDealerRepository carDealerRepository) {
        this.carDealerRepository = carDealerRepository;
    }

    public List<CarDealerDTO> listAllCarDealers() {
        return carDealerRepository.findAll(Sort.by("id")).stream()
                .map(CarDealerDTO::from)
                .toList();
    }

    public CarDealerDTO loadCarDealer(Long id) {
        return CarDealerDTO.from(getCarDealer(id));
    }

    // A kereskedes a jarmuveivel egyutt jon letre: a cascade miatt eleg a kereskedest menteni
    @Transactional
    public CarDealerDTO create(CarDealerSaveDTO dto) {
        CarDealer carDealer = new CarDealer(dto.name(), dto.address());
        for (VehicleDTO vehicle : dto.vehicles()) {
            carDealer.getVehicles().add(toEntity(vehicle));
        }
        return CarDealerDTO.from(carDealerRepository.save(carDealer));
    }

    /**
     * A kapott jarmulista a kereskedes teljes uj allapota:
     * id nelkul = uj, id-vel = meglevo (frissul), ami kimarad = torlodik (orphanRemoval).
     */
    @Transactional
    public CarDealerDTO edit(Long id, CarDealerSaveDTO dto) {
        CarDealer carDealer = getCarDealer(id);
        carDealer.setName(dto.name());
        carDealer.setAddress(dto.address());

        // A meglevo jarmuvek id szerint
        Map<Long, Vehicle> existing = carDealer.getVehicles().stream()
                .collect(Collectors.toMap(Vehicle::getId, Function.identity()));

        // Idegen vagy nem letezo jarmu id: hiba, meg mielott barmit modositanank
        for (VehicleDTO vehicle : dto.vehicles()) {
            if (vehicle.id() != null && !existing.containsKey(vehicle.id())) {
                throw new NotFoundException("A(z) " + vehicle.id() + " azonosítójú jármű nem ehhez a kereskedéshez tartozik.");
            }
        }

        // a) torles: ami meglevo, de nincs benne a kapott listaban
        Set<Long> kept = dto.vehicles().stream()
                .map(VehicleDTO::id)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        carDealer.getVehicles().removeIf(vehicle -> !kept.contains(vehicle.getId()));

        for (VehicleDTO vehicle : dto.vehicles()) {
            if (vehicle.id() != null) {
                // b) meglevo: az adatai frissulnek
                Vehicle entity = existing.get(vehicle.id());
                entity.setBrand(vehicle.brand());
                entity.setModel(vehicle.model());
                entity.setManufactureYear(vehicle.manufactureYear());
                entity.setPrice(vehicle.price());
            } else {
                // c) uj jarmu
                carDealer.getVehicles().add(toEntity(vehicle));
            }
        }

        // saveAndFlush: az uj jarmuvek mar az id-jukkel kerulnek a valaszba
        return CarDealerDTO.from(carDealerRepository.saveAndFlush(carDealer));
    }

    // A listabol kivett jarmut az orphanRemoval torli az adatbazisbol
    @Transactional
    public void deleteCar(Long id, Long vehicleId) {
        CarDealer carDealer = getCarDealer(id);
        boolean removed = carDealer.getVehicles().removeIf(vehicle -> vehicle.getId().equals(vehicleId));
        if (!removed) {
            throw new NotFoundException("A(z) " + vehicleId + " azonosítójú jármű nem ennél a kereskedésnél van.");
        }
        carDealerRepository.save(carDealer);
    }

    private CarDealer getCarDealer(Long id) {
        return carDealerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező kereskedés: " + id));
    }

    private static Vehicle toEntity(VehicleDTO dto) {
        return new Vehicle(dto.brand(), dto.model(), dto.manufactureYear(), dto.price());
    }
}
