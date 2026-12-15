package hu.mik.pte.prog5.eventplanner.dto;

import hu.mik.pte.prog5.eventplanner.entity.Event;

import java.time.LocalDateTime;

public record EventDTO(
        Long id,
        String title,
        String location,
        LocalDateTime startDate,
        Integer capacity,
        Boolean cancelled
) {

    // Entitas -> DTO, ugyanugy, mint a Gyak10 rest-demo BookDto.from metodusa
    public static EventDTO from(Event event) {
        return new EventDTO(event.getId(), event.getTitle(), event.getLocation(),
                event.getStartDate(), event.getCapacity(), event.getCancelled());
    }
}
