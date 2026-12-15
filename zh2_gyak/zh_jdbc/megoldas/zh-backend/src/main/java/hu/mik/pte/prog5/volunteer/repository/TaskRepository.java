package hu.mik.pte.prog5.volunteer.repository;

import hu.mik.pte.prog5.volunteer.model.Task;

import java.util.List;

public interface TaskRepository {

    List<Task> findByProjectId(long projectId);

    Task insert(Task task);
}
