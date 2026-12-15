package hu.mik.pte.prog5.zh.dto;

import hu.mik.pte.prog5.zh.entity.CarDealer;

import java.util.List;

public record CarDealerDTO(Long id, String name, String address, List<VehicleDTO> vehicles) {

    public static CarDealerDTO from(CarDealer carDealer) {
        return new CarDealerDTO(carDealer.getId(), carDealer.getName(), carDealer.getAddress(),
                carDealer.getVehicles().stream().map(VehicleDTO::from).toList());
    }
}
