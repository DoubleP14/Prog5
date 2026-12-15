package hu.mik.pte.prog5.zh.repository;

import hu.mik.pte.prog5.zh.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmail(String email);
}
