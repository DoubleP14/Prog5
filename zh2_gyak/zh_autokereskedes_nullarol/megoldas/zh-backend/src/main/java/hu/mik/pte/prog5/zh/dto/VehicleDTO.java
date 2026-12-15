package hu.mik.pte.prog5.zh.dto;

import hu.mik.pte.prog5.zh.entity.Vehicle;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Ki- es bemenetnek is ez. Mentesnel: id nelkul = uj jarmu, id-vel = meglevo.
public record VehicleDTO(
        Long id,
        @NotBlank(message = "A márka nem lehet üres.") @Size(max = 100) String brand,
        @NotBlank(message = "A típus nem lehet üres.") @Size(max = 100) String model,
        @NotNull(message = "A gyártási év kötelező.")
        @Min(value = 1886, message = "A gyártási év nem lehet 1886 előtti.") Integer manufactureYear,
        @NotNull(message = "Az ár kötelező.")
        @Min(value = 0, message = "Az ár nem lehet negatív.") Integer price) {

    public static VehicleDTO from(Vehicle vehicle) {
        return new VehicleDTO(vehicle.getId(), vehicle.getBrand(), vehicle.getModel(),
                vehicle.getManufactureYear(), vehicle.getPrice());
    }
}
