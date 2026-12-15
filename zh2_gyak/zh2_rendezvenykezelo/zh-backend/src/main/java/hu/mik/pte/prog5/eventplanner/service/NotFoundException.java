package hu.mik.pte.prog5.eventplanner.service;

// Nem letezo rendezveny, resztvevo vagy jelentkezes -> 404 (ApiExceptionHandler)
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
