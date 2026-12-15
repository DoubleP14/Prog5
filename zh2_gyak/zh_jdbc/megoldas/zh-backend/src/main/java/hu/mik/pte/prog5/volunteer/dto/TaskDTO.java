package hu.mik.pte.prog5.volunteer.dto;

import hu.mik.pte.prog5.volunteer.model.Task;

public record TaskDTO(Long id, String description, Boolean done) {

    public static TaskDTO from(Task task) {
        return new TaskDTO(task.id(), task.description(), task.done());
    }
}
