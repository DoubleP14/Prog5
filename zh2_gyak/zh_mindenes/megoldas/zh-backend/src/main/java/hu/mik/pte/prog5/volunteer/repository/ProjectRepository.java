package hu.mik.pte.prog5.volunteer.repository;

import hu.mik.pte.prog5.volunteer.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    // where closed = false and deadline > ? order by deadline
    List<Project> findByClosedFalseAndDeadlineAfterOrderByDeadlineAsc(LocalDate date);
}
