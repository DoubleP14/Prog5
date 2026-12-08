package hu.mik.pte.prog5.zh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "student")
@Getter
@Setter
@NoArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    // A kapcsolat gazdaja a Course (ott van a @JoinTable), ez csak a visszafele iranya.
    // A diak torlesekor ebbol tudjuk, melyik kurzusokbol kell kivenni.
    @ManyToMany(mappedBy = "students")
    private Set<Course> courses = new HashSet<>();
}
