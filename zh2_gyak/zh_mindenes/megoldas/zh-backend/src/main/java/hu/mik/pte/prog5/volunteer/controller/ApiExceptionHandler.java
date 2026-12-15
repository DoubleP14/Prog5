package hu.mik.pte.prog5.volunteer.controller;

import hu.mik.pte.prog5.volunteer.service.ConflictException;
import hu.mik.pte.prog5.volunteer.service.NotFoundException;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    private final MessageSource messageSource;

    public ApiExceptionHandler(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    // A Locale-t a Spring adja, az Accept-Language fejlec alapjan
    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex, Locale locale) {
        String text = messageSource.getMessage(ex.getMessage(), ex.getArgs(), locale);
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, text);
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex, Locale locale) {
        String text = messageSource.getMessage(ex.getMessage(), ex.getArgs(), locale);
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, text);
    }

    // A validacios uzeneteket ({project.name.notblank}) a Spring mar leforditotta
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, Locale locale) {
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (first, second) -> first));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                messageSource.getMessage("error.validation", null, locale));
        problem.setProperty("errors", errors);
        return problem;
    }
}
