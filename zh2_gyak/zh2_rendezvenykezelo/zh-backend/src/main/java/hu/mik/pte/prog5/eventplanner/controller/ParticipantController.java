package hu.mik.pte.prog5.eventplanner.controller;

import hu.mik.pte.prog5.eventplanner.dto.ParticipantDTO;
import hu.mik.pte.prog5.eventplanner.dto.SaveParticipantDTO;
import hu.mik.pte.prog5.eventplanner.service.ParticipantService;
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

// 4. es 6. feladat
@RestController
@RequestMapping("/api/participants")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Résztvevők", description = "Résztvevők kezelése")
public class ParticipantController {

    private final ParticipantService participantService;

    public ParticipantController(ParticipantService participantService) {
        this.participantService = participantService;
    }

    @GetMapping
    @Operation(summary = "Összes résztvevő")
    public List<ParticipantDTO> listAllParticipants() {
        return participantService.listAllParticipants();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy résztvevő lekérdezése")
    @ApiResponse(responseCode = "200", description = "A résztvevő")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen résztvevő")
    public ParticipantDTO loadParticipant(@PathVariable Long id) {
        return participantService.loadParticipant(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új résztvevő")
    @ApiResponse(responseCode = "201", description = "Létrehozva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "409", description = "Az e-mail-cím már foglalt")
    public ParticipantDTO createParticipant(@Valid @RequestBody SaveParticipantDTO dto) {
        return participantService.createParticipant(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Résztvevő módosítása")
    @ApiResponse(responseCode = "200", description = "Módosítva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen résztvevő")
    @ApiResponse(responseCode = "409", description = "Az e-mail-cím már foglalt")
    public ParticipantDTO editParticipant(@PathVariable Long id, @Valid @RequestBody SaveParticipantDTO dto) {
        return participantService.updateParticipant(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Résztvevő törlése", description = "A résztvevő jelentkezései is törlődnek.")
    @ApiResponse(responseCode = "204", description = "Törölve")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen résztvevő")
    public void deleteParticipant(@PathVariable Long id) {
        participantService.deleteParticipant(id);
    }
}
