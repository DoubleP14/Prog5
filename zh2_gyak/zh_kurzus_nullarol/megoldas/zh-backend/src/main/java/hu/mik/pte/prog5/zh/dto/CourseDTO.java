package hu.mik.pte.prog5.zh.dto;

import hu.mik.pte.prog5.zh.entity.Course;

public record CourseDTO(Long id, String name) {

    public static CourseDTO from(Course course) {
        return new CourseDTO(course.getId(), course.getName());
    }
}
