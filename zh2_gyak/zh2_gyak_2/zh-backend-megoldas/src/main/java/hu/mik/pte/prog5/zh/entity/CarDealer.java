package hu.mik.pte.prog5.zh.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

// Lombokbol csak getter/setter: a @Data equals/hashCode-ja egy lista mezovel bajt okozna
@Entity
@Table(name = "car_dealer")
@Getter
@Setter
@NoArgsConstructor
public class CarDealer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String address;

    /**
     * A kereskedes jarmuvei (1-N). A vehicle.car_dealer_id oszlop koti ossze oket.
     * cascade = ALL: a kereskedessel egyutt a jarmuvei is mentodnek, torlodnek.
     * orphanRemoval = true: ha egy jarmu kikerul a listabol, az adatbazisbol is torlodik.
     * Ez kell ahhoz, hogy szerkeszteskor a listabol kivett jarmu tenyleg torlodjon.
     */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "car_dealer_id", nullable = false)
    @OrderBy("id")
    private List<Vehicle> vehicles = new ArrayList<>();
}
