package hu.mik.pte.prog5.volunteer.model;

// Az 1-N kapcsolat itt csak egy szam: a projekt azonositoja (project_id oszlop)
public record Task(Long id, String description, Boolean done, Long projectId) {
}
