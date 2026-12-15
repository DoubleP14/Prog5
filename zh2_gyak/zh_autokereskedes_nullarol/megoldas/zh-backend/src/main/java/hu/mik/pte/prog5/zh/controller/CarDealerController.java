package hu.mik.pte.prog5.zh.controller;

import hu.mik.pte.prog5.zh.dto.CarDealerDTO;
import hu.mik.pte.prog5.zh.dto.CarDealerSaveDTO;
import hu.mik.pte.prog5.zh.service.CarDealerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/car-dealer")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Kereskedések", description = "Autókereskedések és a forgalmazott járműveik")
public class CarDealerController {

    private final CarDealerService carDealerService;

    public CarDealerController(CarDealerService carDealerService) {
        this.carDealerService = carDealerService;
    }

    @GetMapping
    @Operation(summary = "Kereskedések listázása", description = "A járművekkel együtt.")
    public List<CarDealerDTO> listAllCarDealers() {
        return carDealerService.listAllCarDealers();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy kereskedés lekérdezése")
    public CarDealerDTO loadCarDealer(@PathVariable Long id) {
        return carDealerService.loadCarDealer(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új kereskedés", description = "A megadott járművekkel együtt jön létre.")
    public CarDealerDTO create(@Valid @RequestBody CarDealerSaveDTO dto) {
        return carDealerService.create(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Kereskedés módosítása",
            description = "A járműlista a teljes új állapot: id nélkül új, id-vel meglévő, ami kimarad, törlődik.")
    public CarDealerDTO edit(@PathVariable Long id, @Valid @RequestBody CarDealerSaveDTO dto) {
        return carDealerService.edit(id, dto);
    }

    @DeleteMapping("/{id}/{vehicleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Jármű törlése a kereskedésből")
    public void removeCar(@PathVariable Long id, @PathVariable Long vehicleId) {
        carDealerService.deleteCar(id, vehicleId);
    }
}
