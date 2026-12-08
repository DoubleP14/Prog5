package hu.mik.pte.prog5.zh.service;

import hu.mik.pte.prog5.zh.dto.SaveStudentDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.entity.Student;
import hu.mik.pte.prog5.zh.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 3. feladat. A repositoryt az interfeszen keresztul kapja (konstruktoros injektalas a Lombokkal).
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;
    private final ModelMapper modelMapper;

    public List<StudentDTO> listAllStudents() {
        return this.studentRepository.findAll().stream()
                .map(student -> this.modelMapper.map(student, StudentDTO.class))
                .toList();
    }

    public StudentDTO loadStudent(Long id) {
        return this.modelMapper.map(this.getStudent(id), StudentDTO.class);
    }

    @Transactional
    public StudentDTO createStudent(SaveStudentDTO dto) {
        Student student = this.modelMapper.map(dto, Student.class);
        return this.modelMapper.map(this.studentRepository.save(student), StudentDTO.class);
    }

    // Meglevo entitas mentese: elobb ellenorizzuk, hogy letezik-e
    @Transactional
    public StudentDTO updateStudent(Long id, SaveStudentDTO dto) {
        Student student = this.getStudent(id);
        // A ModelMapper a meglevo entitasba masolja a DTO mezoit (az id kimarad, lasd MapperConfig)
        this.modelMapper.map(dto, student);
        return this.modelMapper.map(this.studentRepository.save(student), StudentDTO.class);
    }

    @Transactional
    public void deleteStudent(Long id) {
        Student student = this.getStudent(id);
        // Elobb kivesszuk minden kurzusbol, kulonben a course_student idegen kulcsa megakadalyozna a torlest
        student.getCourses().forEach(course -> course.getStudents().remove(student));
        this.studentRepository.delete(student);
    }

    // Az 5. feladat (CourseService) is ezt hasznalja a letezes ellenorzesere
    Student getStudent(Long id) {
        return this.studentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező hallgató: " + id));
    }
}
