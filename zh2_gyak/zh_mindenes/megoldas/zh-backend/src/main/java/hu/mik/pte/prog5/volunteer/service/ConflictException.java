package hu.mik.pte.prog5.volunteer.service;

// A szoveg helyett egy kulcsot tarol (pl. "error.project.full"), a forditast az ApiExceptionHandler vegzi
public class ConflictException extends RuntimeException {

    private final transient Object[] args;

    public ConflictException(String messageKey, Object... args) {
        super(messageKey);
        this.args = args;
    }

    public Object[] getArgs() {
        return args;
    }
}
