package hu.mik.pte.prog5.zh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// A kereskedesre nincs visszamutato mezo: a kapcsolatot a CarDealer kezeli (egyiranyu @OneToMany)
@Entity
@Table(name = "vehicle")
@Getter
@Setter
@NoArgsConstructor
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String brand;

    @Column(nullable = false)
    private String model;

    // Oszlopnev: manufacture_year (a Spring a camelCase-t magatol snake_case-re forditja)
    @Column(nullable = false)
    private Integer manufactureYear;

    @Column(nullable = false)
    private Integer price;
}
