package hu.mik.pte.prog5.eventplanner.service;

import hu.mik.pte.prog5.eventplanner.dto.ParticipantDTO;
import hu.mik.pte.prog5.eventplanner.dto.SaveParticipantDTO;
import hu.mik.pte.prog5.eventplanner.entity.Participant;
import hu.mik.pte.prog5.eventplanner.repository.ParticipantRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 3. feladat
@Service
@Transactional(readOnly = true)
public class ParticipantService {

    private final ParticipantRepository participantRepository;

    public ParticipantService(ParticipantRepository participantRepository) {
        this.participantRepository = participantRepository;
    }

    public List<ParticipantDTO> listAllParticipants() {
        return participantRepository.findAll(Sort.by("id")).stream()
                .map(ParticipantDTO::from)
                .toList();
    }

    public ParticipantDTO loadParticipant(Long id) {
        return ParticipantDTO.from(getParticipant(id));
    }

    @Transactional
    public ParticipantDTO createParticipant(SaveParticipantDTO dto) {
        if (participantRepository.findByEmail(dto.email()).isPresent()) {
            throw new ConflictException("Már létezik résztvevő ezzel az e-mail-címmel: " + dto.email());
        }
        Participant participant = new Participant(dto.name(), dto.email(), dto.organization());
        return ParticipantDTO.from(participantRepository.save(participant));
    }

    @Transactional
    public ParticipantDTO updateParticipant(Long id, SaveParticipantDTO dto) {
        Participant participant = getParticipant(id);
        // A sajat e-mail-cimet megtarthatja, maset nem veheti at
        participantRepository.findByEmail(dto.email())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("Már létezik résztvevő ezzel az e-mail-címmel: " + dto.email());
                });
        participant.setName(dto.name());
        participant.setEmail(dto.email());
        participant.setOrganization(dto.organization());
        return ParticipantDTO.from(participantRepository.save(participant));
    }

    // A jelentkezeseit az adatbazis torli: event_participant ... ON DELETE CASCADE
    @Transactional
    public void deleteParticipant(Long id) {
        participantRepository.delete(getParticipant(id));
    }

    private Participant getParticipant(Long id) {
        return participantRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező résztvevő: " + id));
    }
}
