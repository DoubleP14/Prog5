package hu.mik.pte.prog5.zh.service;

import hu.mik.pte.prog5.zh.dto.SaveStudentDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.entity.Student;
import hu.mik.pte.prog5.zh.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public List<StudentDTO> listAllStudents() {
        return studentRepository.findAll(Sort.by("id")).stream()
                .map(StudentDTO::from)
                .toList();
    }

    public StudentDTO loadStudent(Long id) {
        return StudentDTO.from(getStudent(id));
    }

    @Transactional
    public StudentDTO createStudent(SaveStudentDTO dto) {
        if (studentRepository.findByEmail(dto.email()).isPresent()) {
            throw new ConflictException("Már létezik hallgató ezzel az e-mail-címmel: " + dto.email());
        }
        return StudentDTO.from(studentRepository.save(new Student(dto.name(), dto.email())));
    }

    @Transactional
    public StudentDTO updateStudent(Long id, SaveStudentDTO dto) {
        Student student = getStudent(id);
        studentRepository.findByEmail(dto.email())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("Már létezik hallgató ezzel az e-mail-címmel: " + dto.email());
                });
        student.setName(dto.name());
        student.setEmail(dto.email());
        return StudentDTO.from(studentRepository.save(student));
    }

    // A course_student-en NINCS ON DELETE CASCADE: elobb ki kell venni a kurzusaibol (a gazda oldalon)
    @Transactional
    public void deleteStudent(Long id) {
        Student student = getStudent(id);
        student.getCourses().forEach(course -> course.getStudents().remove(student));
        studentRepository.delete(student);
    }

    private Student getStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező hallgató: " + id));
    }
}
