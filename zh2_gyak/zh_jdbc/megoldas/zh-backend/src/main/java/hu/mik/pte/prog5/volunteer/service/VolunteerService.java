package hu.mik.pte.prog5.volunteer.service;

import hu.mik.pte.prog5.volunteer.dto.SaveVolunteerDTO;
import hu.mik.pte.prog5.volunteer.dto.VolunteerDTO;
import hu.mik.pte.prog5.volunteer.model.Volunteer;
import hu.mik.pte.prog5.volunteer.repository.VolunteerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class VolunteerService {

    private final VolunteerRepository volunteerRepository;

    public VolunteerService(VolunteerRepository volunteerRepository) {
        this.volunteerRepository = volunteerRepository;
    }

    public List<VolunteerDTO> listAllVolunteers() {
        return volunteerRepository.findAll().stream()
                .map(VolunteerDTO::from)
                .toList();
    }

    public VolunteerDTO loadVolunteer(Long id) {
        return VolunteerDTO.from(getVolunteer(id));
    }

    @Transactional
    public VolunteerDTO createVolunteer(SaveVolunteerDTO dto) {
        if (volunteerRepository.findByEmail(dto.email()).isPresent()) {
            throw new ConflictException("Már létezik önkéntes ezzel az e-mail-címmel: " + dto.email());
        }
        return VolunteerDTO.from(volunteerRepository.insert(new Volunteer(null, dto.name(), dto.email(), dto.phone())));
    }

    @Transactional
    public VolunteerDTO updateVolunteer(Long id, SaveVolunteerDTO dto) {
        getVolunteer(id);
        volunteerRepository.findByEmail(dto.email())
                .filter(other -> !other.id().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("Már létezik önkéntes ezzel az e-mail-címmel: " + dto.email());
                });
        Volunteer volunteer = new Volunteer(id, dto.name(), dto.email(), dto.phone());
        volunteerRepository.update(volunteer);
        return VolunteerDTO.from(volunteer);
    }

    @Transactional
    public void deleteVolunteer(Long id) {
        getVolunteer(id);
        volunteerRepository.delete(id);
    }

    private Volunteer getVolunteer(Long id) {
        return volunteerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező önkéntes: " + id));
    }
}
