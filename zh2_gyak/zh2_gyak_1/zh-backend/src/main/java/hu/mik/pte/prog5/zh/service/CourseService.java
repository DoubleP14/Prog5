package hu.mik.pte.prog5.zh.service;

import hu.mik.pte.prog5.zh.dto.CourseDTO;
import hu.mik.pte.prog5.zh.dto.SaveCourseDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.entity.Course;
import hu.mik.pte.prog5.zh.entity.Student;
import hu.mik.pte.prog5.zh.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * 3. es 5. feladat. Az archivalt kurzus a "torolt" kurzus: a listaban nem jelenik meg,
 * es nem toltheto be, nem modosithato, nem lehet ra jelentkezni.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final StudentService studentService;
    private final ModelMapper modelMapper;

    // A torolt (archivalt) kurzusok nem latszanak
    public List<CourseDTO> listAllCourses() {
        return this.courseRepository.findByArchivedFalseOrderByIdAsc().stream()
                .map(course -> this.modelMapper.map(course, CourseDTO.class))
                .toList();
    }

    public CourseDTO loadCourse(Long id) {
        return this.modelMapper.map(this.getCourse(id), CourseDTO.class);
    }

    @Transactional
    public CourseDTO createCourse(SaveCourseDTO dto) {
        Course course = this.modelMapper.map(dto, Course.class);
        // Az archived oszlop NOT NULL: uj kurzusnal mindig false
        course.setArchived(false);
        return this.modelMapper.map(this.courseRepository.save(course), CourseDTO.class);
    }

    @Transactional
    public CourseDTO updateCourse(Long id, SaveCourseDTO dto) {
        Course course = this.getCourse(id);
        this.modelMapper.map(dto, course);
        if (course.getArchived() == null) {
            course.setArchived(false);
        }
        return this.modelMapper.map(this.courseRepository.save(course), CourseDTO.class);
    }

    // Nem torli a rekordot, csak archivaltta teszi
    @Transactional
    public void deleteCourse(Long id) {
        Course course = this.getCourse(id);
        course.setArchived(true);
        this.courseRepository.save(course);
    }

    // ===== 5. feladat: kurzus - hallgato kapcsolat =====

    public List<StudentDTO> listEnrolledStudents(Long courseId) {
        return this.getCourse(courseId).getStudents().stream()
                .sorted(Comparator.comparing(Student::getId))
                .map(student -> this.modelMapper.map(student, StudentDTO.class))
                .toList();
    }

    // Halmaz (Set): ha mar fel van veve, nem tortenik semmi
    @Transactional
    public void enrollStudent(Long studentId, Long courseId) {
        Course course = this.getCourse(courseId);
        Student student = this.studentService.getStudent(studentId);
        course.getStudents().add(student);
        this.courseRepository.save(course);
    }

    @Transactional
    public void dropStudent(Long studentId, Long courseId) {
        Course course = this.getCourse(courseId);
        Student student = this.studentService.getStudent(studentId);
        if (!course.getStudents().remove(student)) {
            throw new NotFoundException("A hallgató nincs felvéve erre a kurzusra.");
        }
        this.courseRepository.save(course);
    }

    // Letezo es nem archivalt kurzus, kulonben kivetel
    private Course getCourse(Long id) {
        return this.courseRepository.findById(id)
                .filter(course -> !Boolean.TRUE.equals(course.getArchived()))
                .orElseThrow(() -> new NotFoundException("Nem létező kurzus: " + id));
    }
}
