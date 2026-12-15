package hu.mik.pte.prog5.zh.dto;

import hu.mik.pte.prog5.zh.entity.Student;

public record StudentDTO(Long id, String name, String email) {

    public static StudentDTO from(Student student) {
        return new StudentDTO(student.getId(), student.getName(), student.getEmail());
    }
}
