package hu.mik.pte.prog5.volunteer.service;

import hu.mik.pte.prog5.volunteer.dto.VolunteerDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveVolunteerDTO;
import hu.mik.pte.prog5.volunteer.entity.Volunteer;
import hu.mik.pte.prog5.volunteer.repository.VolunteerRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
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
        return volunteerRepository.findAll(Sort.by("id")).stream()
                .map(VolunteerDTO::from)
                .toList();
    }

    public VolunteerDTO loadVolunteer(Long id) {
        return VolunteerDTO.from(getVolunteer(id));
    }

    @Transactional
    public VolunteerDTO createVolunteer(SaveVolunteerDTO dto) {
        if (volunteerRepository.findByEmail(dto.email()).isPresent()) {
            throw new ConflictException("error.volunteer.emailtaken", dto.email());
        }
        Volunteer volunteer = new Volunteer(dto.name(), dto.email(), dto.phone());
        return VolunteerDTO.from(volunteerRepository.save(volunteer));
    }

    @Transactional
    public VolunteerDTO updateVolunteer(Long id, SaveVolunteerDTO dto) {
        Volunteer volunteer = getVolunteer(id);
        // A sajat e-mail-cimet megtarthatja, maset nem veheti at
        volunteerRepository.findByEmail(dto.email())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("error.volunteer.emailtaken", dto.email());
                });
        volunteer.setName(dto.name());
        volunteer.setEmail(dto.email());
        volunteer.setPhone(dto.phone());
        return VolunteerDTO.from(volunteerRepository.save(volunteer));
    }

    // 9. feladat: torolni csak admin tud. A jelentkezeseit az adatbazis torli (ON DELETE CASCADE).
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteVolunteer(Long id) {
        volunteerRepository.delete(getVolunteer(id));
    }

    private Volunteer getVolunteer(Long id) {
        return volunteerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.volunteer.notfound", id));
    }
}
