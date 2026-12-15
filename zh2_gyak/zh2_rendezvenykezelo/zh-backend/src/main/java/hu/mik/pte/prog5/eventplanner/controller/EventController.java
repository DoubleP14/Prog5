package hu.mik.pte.prog5.eventplanner.controller;

import hu.mik.pte.prog5.eventplanner.dto.EventDTO;
import hu.mik.pte.prog5.eventplanner.dto.ParticipantDTO;
import hu.mik.pte.prog5.eventplanner.dto.SaveEventDTO;
import hu.mik.pte.prog5.eventplanner.service.EventService;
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

// 4., 5. es 6. feladat. A @CrossOrigin engedi, hogy az Angular (4200-as port) hivja a backendet.
@RestController
@RequestMapping("/api/events")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Rendezvények", description = "Rendezvények kezelése és jelentkezés a rendezvényekre")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    @Operation(summary = "Összes rendezvény", description = "A lemondott rendezvényeket is visszaadja.")
    public List<EventDTO> listAllEvents() {
        return eventService.listAllEvents();
    }

    @GetMapping("/upcoming")
    @Operation(summary = "Közelgő rendezvények",
            description = "A nem lemondott, jövőbeli rendezvények kezdési időpont szerint növekvő sorrendben.")
    public List<EventDTO> listUpcomingEvents() {
        return eventService.listUpcomingEvents();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy rendezvény lekérdezése")
    @ApiResponse(responseCode = "200", description = "A rendezvény")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény")
    public EventDTO loadEvent(@PathVariable Long id) {
        return eventService.loadEvent(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új rendezvény")
    @ApiResponse(responseCode = "201", description = "Létrehozva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    public EventDTO createEvent(@Valid @RequestBody SaveEventDTO dto) {
        return eventService.createEvent(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Rendezvény módosítása")
    @ApiResponse(responseCode = "200", description = "Módosítva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény")
    public EventDTO editEvent(@PathVariable Long id, @Valid @RequestBody SaveEventDTO dto) {
        return eventService.updateEvent(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Rendezvény lemondása", description = "A rekord megmarad, csak a cancelled értéke lesz true.")
    @ApiResponse(responseCode = "204", description = "Lemondva")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény")
    public void cancelEvent(@PathVariable Long id) {
        eventService.cancelEvent(id);
    }

    // ===== 5. feladat: jelentkezes =====

    @GetMapping("/{eventId}/participants")
    @Operation(summary = "Egy rendezvény résztvevői")
    @ApiResponse(responseCode = "200", description = "A jelentkezett résztvevők")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény")
    public List<ParticipantDTO> listParticipants(@PathVariable Long eventId) {
        return eventService.listParticipants(eventId);
    }

    @PutMapping("/{eventId}/participants/{participantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Jelentkezés egy rendezvényre")
    @ApiResponse(responseCode = "204", description = "Sikeres jelentkezés")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény vagy résztvevő")
    @ApiResponse(responseCode = "409", description = "Lemondott vagy betelt rendezvény, vagy már jelentkezett")
    public void registerParticipant(@PathVariable Long eventId, @PathVariable Long participantId) {
        eventService.registerParticipant(eventId, participantId);
    }

    @DeleteMapping("/{eventId}/participants/{participantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Lejelentkezés egy rendezvényről")
    @ApiResponse(responseCode = "204", description = "Jelentkezés törölve")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény, résztvevő vagy jelentkezés")
    public void unregisterParticipant(@PathVariable Long eventId, @PathVariable Long participantId) {
        eventService.unregisterParticipant(eventId, participantId);
    }
}
