package hu.mik.pte.prog5.zh.repository;

import hu.mik.pte.prog5.zh.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 2. feladat. A JpaRepository adja: findAll (osszes), findById (id alapjan), save (mentes, uj es meglevo).
 * Kulon torles nem kell: a kurzus torlese csak az archived flaget allitja (CourseService).
 */
public interface CourseRepository extends JpaRepository<Course, Long> {

    // A metodus nevebol general lekerdezest: ... where archived = false order by id
    List<Course> findByArchivedFalseOrderByIdAsc();
}
