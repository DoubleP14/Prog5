package hu.mik.pte.prog5.volunteer.model;

import java.time.LocalDate;

// JDBC-nel nincs @Entity: egy sima record, a mezok a tabla oszlopai (Gyak8 jdbc-demo minta)
public record Project(Long id, String name, String location, LocalDate deadline,
                      Integer maxVolunteers, Boolean closed) {
}
