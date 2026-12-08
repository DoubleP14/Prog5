package hu.mik.pte.prog5.zh.controller;

import hu.mik.pte.prog5.zh.dto.CarDealerDTO;
import hu.mik.pte.prog5.zh.dto.CarDealerSaveDTO;
import hu.mik.pte.prog5.zh.service.CarDealerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

// 3. feladat: minden vegpont a /api/car-dealer alatt
@RestController
@RequestMapping("/api/car-dealer")
@RequiredArgsConstructor
// 6. feladat: az Angular (localhost:4200) is hivhassa a backendet, kulonben a bongeszo blokkolja (CORS)
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Kereskedések", description = "Autókereskedések és a forgalmazott járműveik kezelése")
public class CarDealerController {

    private final CarDealerService carDealerService;

    @GetMapping
    @Operation(summary = "Kereskedések listázása", description = "Az összes kereskedés a járműveivel együtt.")
    public List<CarDealerDTO> listAllCarDealers() {
        return this.carDealerService.listAllCarDealers();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy kereskedés lekérése", description = "A kereskedés adatai és a forgalmazott járművei.")
    @ApiResponse(responseCode = "200", description = "A kereskedés")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kereskedés")
    public CarDealerDTO loadCarDealer(@Parameter(description = "A kereskedés azonosítója", example = "1") @PathVariable Long id) {
        return this.carDealerService.loadCarDealer(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új kereskedés", description = "A kereskedés a megadott járművekkel együtt jön létre.")
    @ApiResponse(responseCode = "201", description = "Létrehozva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok, pl. üres mező")
    public CarDealerDTO create(@Valid @RequestBody CarDealerSaveDTO dto) {
        return this.carDealerService.create(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Kereskedés módosítása",
            description = "A járműlista a teljes új állapot: id nélküli jármű új, id-vel meglévő (frissül), ami kimarad, törlődik.")
    @ApiResponse(responseCode = "200", description = "Módosítva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kereskedés, vagy idegen jármű azonosító")
    public CarDealerDTO edit(@Parameter(description = "A kereskedés azonosítója", example = "1") @PathVariable Long id,
                             @Valid @RequestBody CarDealerSaveDTO dto) {
        return this.carDealerService.edit(id, dto);
    }

    @DeleteMapping("/{id}/{vehicleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Jármű törlése a kereskedésből")
    @ApiResponse(responseCode = "204", description = "Törölve")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kereskedés, vagy a jármű nem hozzá tartozik")
    public void removeCar(@Parameter(description = "A kereskedés azonosítója", example = "1") @PathVariable Long id,
                          @Parameter(description = "A jármű azonosítója", example = "2") @PathVariable Long vehicleId) {
        this.carDealerService.deleteCar(id, vehicleId);
    }
}
