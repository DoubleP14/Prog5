package hu.mik.pte.prog5.volunteer.repository;

import hu.mik.pte.prog5.volunteer.model.Volunteer;

import java.util.List;
import java.util.Optional;

public interface VolunteerRepository {

    List<Volunteer> findAll();

    Optional<Volunteer> findById(long id);

    Optional<Volunteer> findByEmail(String email);

    Volunteer insert(Volunteer volunteer);

    void update(Volunteer volunteer);

    void delete(long id);
}
