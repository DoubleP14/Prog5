package hu.mik.pte.prog5.zh.controller;

import hu.mik.pte.prog5.zh.dto.SaveStudentDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Hallgatók", description = "Hallgatók kezelése")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    @Operation(summary = "Hallgatók listázása")
    public List<StudentDTO> listAllStudents() {
        return studentService.listAllStudents();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy hallgató lekérdezése")
    public StudentDTO loadStudent(@PathVariable Long id) {
        return studentService.loadStudent(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új hallgató")
    public StudentDTO createStudent(@Valid @RequestBody SaveStudentDTO dto) {
        return studentService.createStudent(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Hallgató módosítása")
    public StudentDTO editStudent(@PathVariable Long id, @Valid @RequestBody SaveStudentDTO dto) {
        return studentService.updateStudent(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hallgató törlése", description = "A kurzusfelvételei is megszűnnek.")
    public void deleteStudent(@PathVariable Long id) {
        studentService.deleteStudent(id);
    }
}
