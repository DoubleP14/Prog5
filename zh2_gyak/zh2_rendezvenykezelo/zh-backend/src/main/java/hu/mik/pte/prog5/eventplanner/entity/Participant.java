package hu.mik.pte.prog5.eventplanner.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Participant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String organization;

    // A JPA-nak kell az ures konstruktor
    protected Participant() {
    }

    public Participant(String name, String email, String organization) {
        this.name = name;
        this.email = email;
        this.organization = organization;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getOrganization() {
        return organization;
    }

    public void setOrganization(String organization) {
        this.organization = organization;
    }

    // A Set ez alapjan donti el, hogy a resztvevo mar benne van-e
    @Override
    public boolean equals(Object o) {
        return o instanceof Participant other && id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Participant.class.hashCode();
    }
}
