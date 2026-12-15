package hu.mik.pte.prog5.eventplanner.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
public class Event {

    // BIGSERIAL oszlop: az adatbazis adja az erteket
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String location;

    // Az oszlop neve start_date, a Spring a startDate-bol magatol ezt kepzi
    @Column(nullable = false)
    private LocalDateTime startDate;

    @Column(nullable = false)
    private Integer capacity;

    // Az oszlop NOT NULL es nincs adatbazis oldali default: uj rendezvenynel false
    @Column(nullable = false)
    private Boolean cancelled = false;

    // 5. feladat: az event_participant kapcsolotabla
    @ManyToMany
    @JoinTable(name = "event_participant",
            joinColumns = @JoinColumn(name = "event_id"),
            inverseJoinColumns = @JoinColumn(name = "participant_id"))
    private Set<Participant> participants = new HashSet<>();

    // A JPA-nak kell az ures konstruktor
    protected Event() {
    }

    public Event(String title, String location, LocalDateTime startDate, Integer capacity) {
        this.title = title;
        this.location = location;
        this.startDate = startDate;
        this.capacity = capacity;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Boolean getCancelled() {
        return cancelled;
    }

    public void setCancelled(Boolean cancelled) {
        this.cancelled = cancelled;
    }

    public Set<Participant> getParticipants() {
        return participants;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Event other && id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Event.class.hashCode();
    }
}
