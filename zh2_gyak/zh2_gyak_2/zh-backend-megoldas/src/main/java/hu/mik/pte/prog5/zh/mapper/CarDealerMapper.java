package hu.mik.pte.prog5.zh.mapper;

import hu.mik.pte.prog5.zh.dto.CarDealerDTO;
import hu.mik.pte.prog5.zh.dto.CarDealerSaveDTO;
import hu.mik.pte.prog5.zh.dto.VehicleDTO;
import hu.mik.pte.prog5.zh.entity.CarDealer;
import hu.mik.pte.prog5.zh.entity.Vehicle;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

/**
 * 2. feladat: MapStruct mapper.
 * Csak az interfeszt irjuk meg, az implementaciot (CarDealerMapperImpl) a MapStruct generalja forditaskor
 * a target/generated-sources mappaba. A componentModel = "spring" miatt Spring bean lesz belole,
 * igy a service injektalni tudja.
 */
@Mapper(componentModel = "spring")
public interface CarDealerMapper {

    // ===== Entitas -> DTO =====

    // A vehicles listat is atalakitja, a lenti toDto(Vehicle) metodussal
    CarDealerDTO toDto(CarDealer carDealer);

    List<CarDealerDTO> toDtoList(List<CarDealer> carDealers);

    VehicleDTO toDto(Vehicle vehicle);

    // ===== DTO -> uj entitas (letrehozas) =====

    // Az id-t az adatbazis adja, a jarmuveket a toEntity(VehicleDTO) alakitja at
    @Mapping(target = "id", ignore = true)
    CarDealer toEntity(CarDealerSaveDTO dto);

    // Uj jarmu: a kliens altal kuldott id-t figyelmen kivul hagyjuk
    @Mapping(target = "id", ignore = true)
    Vehicle toEntity(VehicleDTO dto);

    // ===== DTO -> meglevo entitas (szerkesztes) =====

    /**
     * A kereskedes sajat mezoit (nev, cim) frissiti a meglevo entitasban.
     * A jarmuvek listajat itt kihagyjuk: azt a service hasonlitja ossze elemenkent
     * (torolt, uj, modositott jarmu), mert egy egyszeru lista-csere minden jarmuvet ujra letrehozna.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "vehicles", ignore = true)
    void updateEntity(CarDealerSaveDTO dto, @MappingTarget CarDealer carDealer);

    // Egy meglevo jarmu adatainak frissitese (az id nem valtozik)
    @Mapping(target = "id", ignore = true)
    void updateEntity(VehicleDTO dto, @MappingTarget Vehicle vehicle);
}
