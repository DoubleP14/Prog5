package hu.mik.pte.prog5.zh.repository;

import hu.mik.pte.prog5.zh.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 2. feladat. A JpaRepository adja: findAll, findById, save es delete / deleteById.
 */
public interface StudentRepository extends JpaRepository<Student, Long> {
}
