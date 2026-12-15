package hu.mik.pte.prog5.volunteer.controller;

import hu.mik.pte.prog5.volunteer.dto.VolunteerDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveVolunteerDTO;
import hu.mik.pte.prog5.volunteer.service.VolunteerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
@RequestMapping("/api/volunteers")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Önkéntesek", description = "Önkéntesek kezelése")
public class VolunteerController {

    private final VolunteerService volunteerService;

    public VolunteerController(VolunteerService volunteerService) {
        this.volunteerService = volunteerService;
    }

    @GetMapping
    @Operation(summary = "Összes önkéntes")
    public List<VolunteerDTO> listAllVolunteers() {
        return volunteerService.listAllVolunteers();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy önkéntes lekérdezése")
    @ApiResponse(responseCode = "200", description = "Az önkéntes")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen önkéntes")
    public VolunteerDTO loadVolunteer(@PathVariable Long id) {
        return volunteerService.loadVolunteer(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új önkéntes")
    @ApiResponse(responseCode = "201", description = "Létrehozva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "409", description = "Az e-mail-cím már foglalt")
    public VolunteerDTO createVolunteer(@Valid @RequestBody SaveVolunteerDTO dto) {
        return volunteerService.createVolunteer(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Önkéntes módosítása")
    @ApiResponse(responseCode = "200", description = "Módosítva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen önkéntes")
    @ApiResponse(responseCode = "409", description = "Az e-mail-cím már foglalt")
    public VolunteerDTO editVolunteer(@PathVariable Long id, @Valid @RequestBody SaveVolunteerDTO dto) {
        return volunteerService.updateVolunteer(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Önkéntes törlése", description = "Az önkéntes jelentkezései is törlődnek.")
    @ApiResponse(responseCode = "204", description = "Törölve")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen önkéntes")
    public void deleteVolunteer(@PathVariable Long id) {
        volunteerService.deleteVolunteer(id);
    }
}
