package hu.mik.pte.prog5.volunteer.repository;

import hu.mik.pte.prog5.volunteer.model.Project;
import hu.mik.pte.prog5.volunteer.model.Volunteer;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// A service ezt az interface-t kapja ("az interface-re hivatkozzon"), a megvalositas a JdbcProjectRepository
public interface ProjectRepository {

    List<Project> findAll();

    Optional<Project> findById(long id);

    // nem lezart, a megadott datumnal kesobbi hataridoju projektek, hatarido szerint
    List<Project> findOpen(LocalDate date);

    Project insert(Project project);

    void update(Project project);

    // N-M: a project_volunteer kapcsolotabla
    List<Volunteer> findVolunteers(long projectId);

    int countVolunteers(long projectId);

    boolean hasVolunteer(long projectId, long volunteerId);

    void addVolunteer(long projectId, long volunteerId);

    int removeVolunteer(long projectId, long volunteerId);
}
