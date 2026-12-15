package hu.mik.pte.prog5.zh.service;

import hu.mik.pte.prog5.zh.dto.CourseDTO;
import hu.mik.pte.prog5.zh.dto.SaveCourseDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.entity.Course;
import hu.mik.pte.prog5.zh.entity.Student;
import hu.mik.pte.prog5.zh.repository.CourseRepository;
import hu.mik.pte.prog5.zh.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;

    public CourseService(CourseRepository courseRepository, StudentRepository studentRepository) {
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
    }

    // csak a nem archivalt kurzusok
    public List<CourseDTO> listAllCourses() {
        return courseRepository.findByArchivedFalseOrderByIdAsc().stream()
                .map(CourseDTO::from)
                .toList();
    }

    public CourseDTO loadCourse(Long id) {
        return CourseDTO.from(getCourse(id));
    }

    @Transactional
    public CourseDTO createCourse(SaveCourseDTO dto) {
        Course course = new Course(dto.name());
        course.setArchived(false);
        return CourseDTO.from(courseRepository.save(course));
    }

    @Transactional
    public CourseDTO updateCourse(Long id, SaveCourseDTO dto) {
        Course course = getCourse(id);
        course.setName(dto.name());
        return CourseDTO.from(courseRepository.save(course));
    }

    // nem torli a rekordot, csak archivalja
    @Transactional
    public void deleteCourse(Long id) {
        Course course = getCourse(id);
        course.setArchived(true);
        courseRepository.save(course);
    }

    // ===== 5. feladat =====

    public List<StudentDTO> listEnrolledStudents(Long courseId) {
        return getCourse(courseId).getStudents().stream()
                .sorted(Comparator.comparing(Student::getId))
                .map(StudentDTO::from)
                .toList();
    }

    @Transactional
    public void enrollStudent(Long courseId, Long studentId) {
        Course course = getCourse(courseId);
        Student student = getStudent(studentId);
        if (course.getStudents().contains(student)) {
            throw new ConflictException("A hallgató már fel van véve erre a kurzusra.");
        }
        course.getStudents().add(student);
        courseRepository.save(course);
    }

    @Transactional
    public void dropStudent(Long courseId, Long studentId) {
        Course course = getCourse(courseId);
        Student student = getStudent(studentId);
        if (!course.getStudents().remove(student)) {
            throw new NotFoundException("A hallgató nincs felvéve erre a kurzusra.");
        }
        courseRepository.save(course);
    }

    // Letezo es NEM archivalt kurzus, kulonben kivetel
    private Course getCourse(Long id) {
        return courseRepository.findById(id)
                .filter(course -> !course.getArchived())
                .orElseThrow(() -> new NotFoundException("Nem létező kurzus: " + id));
    }

    private Student getStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező hallgató: " + id));
    }
}
