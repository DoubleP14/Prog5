package hu.mik.pte.prog5.zh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

// Lombokbol szandekosan csak getter/setter: a @Data equals/hashCode/toString-je a kapcsolat miatt
// vegtelen ciklust vagy felesleges lazy betoltest okozhatna
@Entity
@Table(name = "course")
@Getter
@Setter
@NoArgsConstructor
public class Course {

    // A tabla id oszlopa SERIAL, az adatbazis adja az erteket
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    // Az oszlop NOT NULL: uj kurzusnal alapbol false
    @Column(nullable = false)
    private Boolean archived = false;

    // 5. feladat: a course_student kapcsolotabla
    @ManyToMany
    @JoinTable(name = "course_student",
            joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "student_id"))
    private Set<Student> students = new HashSet<>();

    // Ha a mapping null-t irna bele, mentes elott akkor is false legyen
    @PrePersist
    void alapertekek() {
        if (this.archived == null) {
            this.archived = false;
        }
    }
}
