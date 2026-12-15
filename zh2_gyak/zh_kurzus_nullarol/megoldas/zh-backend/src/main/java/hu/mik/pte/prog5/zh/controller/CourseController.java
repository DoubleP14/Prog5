package hu.mik.pte.prog5.zh.controller;

import hu.mik.pte.prog5.zh.dto.CourseDTO;
import hu.mik.pte.prog5.zh.dto.SaveCourseDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.service.CourseService;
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
@RequestMapping("/api/courses")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Kurzusok", description = "Kurzusok kezelése és a hallgatók kurzusfelvétele")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    @Operation(summary = "Kurzusok listázása", description = "Csak a nem archivált kurzusok.")
    public List<CourseDTO> listAllCourses() {
        return courseService.listAllCourses();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy kurzus lekérdezése")
    public CourseDTO loadCourse(@PathVariable Long id) {
        return courseService.loadCourse(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új kurzus")
    public CourseDTO createCourse(@Valid @RequestBody SaveCourseDTO dto) {
        return courseService.createCourse(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Kurzus módosítása")
    public CourseDTO editCourse(@PathVariable Long id, @Valid @RequestBody SaveCourseDTO dto) {
        return courseService.updateCourse(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Kurzus törlése", description = "Nem törli a rekordot, csak archiválja.")
    public void deleteCourse(@PathVariable Long id) {
        courseService.deleteCourse(id);
    }

    @GetMapping("/{courseId}/students")
    @Operation(summary = "A kurzus hallgatói")
    public List<StudentDTO> listEnrolledStudents(@PathVariable Long courseId) {
        return courseService.listEnrolledStudents(courseId);
    }

    @PutMapping("/{courseId}/students/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hallgató felvétele a kurzusra")
    public void enrollStudent(@PathVariable Long courseId, @PathVariable Long studentId) {
        courseService.enrollStudent(courseId, studentId);
    }

    @DeleteMapping("/{courseId}/students/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hallgató kivétele a kurzusról")
    public void dropStudent(@PathVariable Long courseId, @PathVariable Long studentId) {
        courseService.dropStudent(courseId, studentId);
    }
}
