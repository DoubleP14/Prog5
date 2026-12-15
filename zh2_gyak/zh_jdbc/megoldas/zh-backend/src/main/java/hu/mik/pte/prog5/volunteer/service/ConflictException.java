package hu.mik.pte.prog5.volunteer.service;

// A keres ertelmes, de a jelenlegi allapottal utkozik (foglalt e-mail, betelt projekt...) -> 409
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
