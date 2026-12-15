package hu.mik.pte.prog5.volunteer.service;

// A szoveg helyett egy kulcsot tarol (pl. "error.project.notfound"), a forditast az ApiExceptionHandler vegzi
public class NotFoundException extends RuntimeException {

    private final transient Object[] args;

    public NotFoundException(String messageKey, Object... args) {
        super(messageKey);
        this.args = args;
    }

    public Object[] getArgs() {
        return args;
    }
}
