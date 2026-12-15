package hu.mik.pte.prog5.eventplanner.service;

import hu.mik.pte.prog5.eventplanner.dto.EventDTO;
import hu.mik.pte.prog5.eventplanner.dto.ParticipantDTO;
import hu.mik.pte.prog5.eventplanner.dto.SaveEventDTO;
import hu.mik.pte.prog5.eventplanner.entity.Event;
import hu.mik.pte.prog5.eventplanner.entity.Participant;
import hu.mik.pte.prog5.eventplanner.repository.EventRepository;
import hu.mik.pte.prog5.eventplanner.repository.ParticipantRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

// 3. es 5. feladat
@Service
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final ParticipantRepository participantRepository;

    public EventService(EventRepository eventRepository, ParticipantRepository participantRepository) {
        this.eventRepository = eventRepository;
        this.participantRepository = participantRepository;
    }

    // Minden rendezveny, a lemondottak is (a DTO cancelled mezoje mutatja)
    public List<EventDTO> listAllEvents() {
        return eventRepository.findAll(Sort.by("id")).stream()
                .map(EventDTO::from)
                .toList();
    }

    // Nem lemondott, a hivas pillanatanal kesobbi rendezvenyek
    public List<EventDTO> listUpcomingEvents() {
        return eventRepository.findByCancelledFalseAndStartDateAfterOrderByStartDateAsc(LocalDateTime.now()).stream()
                .map(EventDTO::from)
                .toList();
    }

    public EventDTO loadEvent(Long id) {
        return EventDTO.from(getEvent(id));
    }

    @Transactional
    public EventDTO createEvent(SaveEventDTO dto) {
        Event event = new Event(dto.title(), dto.location(), dto.startDate(), dto.capacity());
        event.setCancelled(false);
        return EventDTO.from(eventRepository.save(event));
    }

    @Transactional
    public EventDTO updateEvent(Long id, SaveEventDTO dto) {
        Event event = getEvent(id);
        event.setTitle(dto.title());
        event.setLocation(dto.location());
        event.setStartDate(dto.startDate());
        event.setCapacity(dto.capacity());
        return EventDTO.from(eventRepository.save(event));
    }

    // Nem torli a rekordot, csak lemondottra allitja
    @Transactional
    public void cancelEvent(Long id) {
        Event event = getEvent(id);
        event.setCancelled(true);
        eventRepository.save(event);
    }

    // ===== 5. feladat: jelentkezes =====

    public List<ParticipantDTO> listParticipants(Long eventId) {
        return getEvent(eventId).getParticipants().stream()
                .sorted(Comparator.comparing(Participant::getId))
                .map(ParticipantDTO::from)
                .toList();
    }

    @Transactional
    public void registerParticipant(Long eventId, Long participantId) {
        Event event = getEvent(eventId);
        Participant participant = getParticipant(participantId);

        if (event.getCancelled()) {
            throw new ConflictException("A rendezvény le van mondva: " + eventId);
        }
        if (event.getParticipants().contains(participant)) {
            throw new ConflictException("A résztvevő már jelentkezett erre a rendezvényre.");
        }
        if (event.getParticipants().size() >= event.getCapacity()) {
            throw new ConflictException("A rendezvény betelt.");
        }

        event.getParticipants().add(participant);
        eventRepository.save(event);
    }

    @Transactional
    public void unregisterParticipant(Long eventId, Long participantId) {
        Event event = getEvent(eventId);
        Participant participant = getParticipant(participantId);

        if (!event.getParticipants().remove(participant)) {
            throw new NotFoundException("A résztvevő nem jelentkezett erre a rendezvényre.");
        }
        eventRepository.save(event);
    }

    private Event getEvent(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező rendezvény: " + id));
    }

    private Participant getParticipant(Long id) {
        return participantRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező résztvevő: " + id));
    }
}
