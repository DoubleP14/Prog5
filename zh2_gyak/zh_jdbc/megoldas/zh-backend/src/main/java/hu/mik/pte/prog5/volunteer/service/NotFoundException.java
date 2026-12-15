package hu.mik.pte.prog5.volunteer.service;

// Nem letezo projekt, onkentes vagy jelentkezes -> 404 (ApiExceptionHandler)
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
