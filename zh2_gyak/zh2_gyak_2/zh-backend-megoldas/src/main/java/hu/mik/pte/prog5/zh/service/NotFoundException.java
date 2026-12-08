package hu.mik.pte.prog5.zh.service;

// Nem letezo kereskedes vagy jarmu. Az ApiExceptionHandler 404-es valaszt csinal belole.
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
