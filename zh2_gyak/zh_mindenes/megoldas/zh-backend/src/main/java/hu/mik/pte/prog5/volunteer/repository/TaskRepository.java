package hu.mik.pte.prog5.volunteer.repository;

import hu.mik.pte.prog5.volunteer.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    // A project mezo id-je alapjan: where project_id = ? order by id
    List<Task> findByProjectIdOrderByIdAsc(Long projectId);
}
