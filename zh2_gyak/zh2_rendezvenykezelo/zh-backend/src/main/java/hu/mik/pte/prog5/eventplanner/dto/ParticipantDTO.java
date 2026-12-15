package hu.mik.pte.prog5.eventplanner.dto;

import hu.mik.pte.prog5.eventplanner.entity.Participant;

public record ParticipantDTO(
        Long id,
        String name,
        String email,
        String organization
) {

    public static ParticipantDTO from(Participant participant) {
        return new ParticipantDTO(participant.getId(), participant.getName(),
                participant.getEmail(), participant.getOrganization());
    }
}
