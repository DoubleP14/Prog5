package hu.mik.pte.prog5.zh.controller;

import hu.mik.pte.prog5.zh.dto.SaveStudentDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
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

/**
 * 4. feladat. A feladat szerint a mentesek StudentDTO-t kapnak, a service viszont SaveStudentDTO-t var:
 * a ketto kozotti atalakitast is a ModelMapper vegzi.
 */
@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Hallgatók", description = "Hallgatók kezelése")
public class StudentController {

    private final StudentService studentService;
    private final ModelMapper modelMapper;

    @GetMapping
    @Operation(summary = "Hallgatók listázása")
    public List<StudentDTO> listAllStudents() {
        return this.studentService.listAllStudents();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy hallgató lekérése")
    @ApiResponse(responseCode = "200", description = "A hallgató")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen hallgató")
    public StudentDTO loadStudent(@Parameter(description = "A hallgató azonosítója", example = "1") @PathVariable Long id) {
        return this.studentService.loadStudent(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új hallgató", description = "A név nem lehet üres, az e-mail címnek érvényesnek kell lennie.")
    @ApiResponse(responseCode = "201", description = "Létrehozva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "409", description = "Ezzel az e-mail címmel már van hallgató")
    public StudentDTO createStudent(@Valid @RequestBody StudentDTO dto) {
        return this.studentService.createStudent(this.modelMapper.map(dto, SaveStudentDTO.class));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Hallgató módosítása")
    @ApiResponse(responseCode = "200", description = "Módosítva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen hallgató")
    public StudentDTO editStudent(@Parameter(description = "A hallgató azonosítója", example = "1") @PathVariable Long id,
                                  @Valid @RequestBody StudentDTO dto) {
        return this.studentService.updateStudent(id, this.modelMapper.map(dto, SaveStudentDTO.class));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hallgató törlése", description = "A hallgatót minden kurzusról is kiveszi.")
    @ApiResponse(responseCode = "204", description = "Törölve")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen hallgató")
    public void deleteStudent(@Parameter(description = "A hallgató azonosítója", example = "1") @PathVariable Long id) {
        this.studentService.deleteStudent(id);
    }
}
