package hu.mik.pte.prog5.eventplanner.repository;

import hu.mik.pte.prog5.eventplanner.entity.Participant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 2. feladat. A JpaRepository adja: findAll, findById, save, delete.
 */
public interface ParticipantRepository extends JpaRepository<Participant, Long> {

    Optional<Participant> findByEmail(String email);
}
