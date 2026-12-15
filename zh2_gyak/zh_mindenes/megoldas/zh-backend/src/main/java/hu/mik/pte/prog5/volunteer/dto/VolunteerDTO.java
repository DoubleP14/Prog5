package hu.mik.pte.prog5.volunteer.dto;

import hu.mik.pte.prog5.volunteer.entity.Volunteer;

public record VolunteerDTO(Long id, String name, String email, String phone) {

    public static VolunteerDTO from(Volunteer volunteer) {
        return new VolunteerDTO(volunteer.getId(), volunteer.getName(), volunteer.getEmail(), volunteer.getPhone());
    }
}
