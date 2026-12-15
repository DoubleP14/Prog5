package hu.mik.pte.prog5.eventplanner.service;

// A keres ertelmes, de a jelenlegi allapottal utkozik (foglalt e-mail, betelt rendezveny...) -> 409
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
