package hu.mik.pte.prog5.volunteer.dto;

import hu.mik.pte.prog5.volunteer.entity.Project;

import java.time.LocalDate;

public record ProjectDTO(Long id, String name, String location, LocalDate deadline,
                         Integer maxVolunteers, Boolean closed) {

    public static ProjectDTO from(Project project) {
        return new ProjectDTO(project.getId(), project.getName(), project.getLocation(),
                project.getDeadline(), project.getMaxVolunteers(), project.getClosed());
    }
}
