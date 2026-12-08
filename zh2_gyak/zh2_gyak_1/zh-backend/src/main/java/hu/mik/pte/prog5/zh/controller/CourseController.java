package hu.mik.pte.prog5.zh.controller;

import hu.mik.pte.prog5.zh.dto.CourseDTO;
import hu.mik.pte.prog5.zh.dto.SaveCourseDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

// 4. feladat. Az Angular felulet a 4200-as portrol hivja, ezert kell a CORS engedely.
@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Kurzusok", description = "Kurzusok kezelése és a hallgatók kurzusra jelentkezése")
public class CourseController {

    private final CourseService courseService;

    @GetMapping
    @Operation(summary = "Kurzusok listázása", description = "Az összes nem archivált (nem törölt) kurzus.")
    public List<CourseDTO> listAllCourses() {
        return this.courseService.listAllCourses();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy kurzus lekérése", description = "Nem létező vagy archivált kurzusnál 404.")
    @ApiResponse(responseCode = "200", description = "A kurzus")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kurzus")
    public CourseDTO loadCourse(@Parameter(description = "A kurzus azonosítója", example = "1") @PathVariable Long id) {
        return this.courseService.loadCourse(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új kurzus", description = "Az új kurzus nem archivált.")
    @ApiResponse(responseCode = "201", description = "Létrehozva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok, pl. üres név")
    public CourseDTO createCourse(@Valid @RequestBody SaveCourseDTO dto) {
        return this.courseService.createCourse(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Kurzus módosítása")
    @ApiResponse(responseCode = "200", description = "Módosítva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kurzus")
    public CourseDTO editCourse(@Parameter(description = "A kurzus azonosítója", example = "1") @PathVariable Long id,
                                @Valid @RequestBody SaveCourseDTO dto) {
        return this.courseService.updateCourse(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Kurzus törlése", description = "Nem törli a rekordot, csak archiválja (archived = true).")
    @ApiResponse(responseCode = "204", description = "Archiválva")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kurzus")
    public void deleteCourse(@Parameter(description = "A kurzus azonosítója", example = "1") @PathVariable Long id) {
        this.courseService.deleteCourse(id);
    }

    // ===== 5. feladat =====

    @GetMapping("/{courseId}/students")
    @Operation(summary = "A kurzus hallgatói", description = "A kurzusra felvett összes hallgató.")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kurzus")
    public List<StudentDTO> listEnrolledStudents(
            @Parameter(description = "A kurzus azonosítója", example = "1") @PathVariable Long courseId) {
        return this.courseService.listEnrolledStudents(courseId);
    }

    // PUT, mert idempotens: tobbszor meghivva is ugyanaz az eredmeny (a hallgato fel van veve)
    @PutMapping("/{courseId}/students/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hallgató felvétele a kurzusra")
    @ApiResponse(responseCode = "204", description = "Felvéve")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kurzus vagy hallgató")
    public void enrollStudent(
            @Parameter(description = "A hallgató azonosítója", example = "1") @PathVariable Long studentId,
            @Parameter(description = "A kurzus azonosítója", example = "1") @PathVariable Long courseId) {
        this.courseService.enrollStudent(studentId, courseId);
    }

    @DeleteMapping("/{courseId}/students/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hallgató kivétele a kurzusról")
    @ApiResponse(responseCode = "204", description = "Kivéve")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kurzus, hallgató, vagy a hallgató nincs felvéve")
    public void dropStudent(
            @Parameter(description = "A hallgató azonosítója", example = "1") @PathVariable Long studentId,
            @Parameter(description = "A kurzus azonosítója", example = "1") @PathVariable Long courseId) {
        this.courseService.dropStudent(studentId, courseId);
    }
}
