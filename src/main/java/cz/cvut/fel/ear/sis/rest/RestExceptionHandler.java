package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.exception.EnrollmentException;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.exception.RoomAllocationException;
import cz.cvut.fel.ear.sis.exception.SisException;
import jakarta.persistence.OptimisticLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/** Maps business exceptions to HTTP status codes. */
@RestControllerAdvice
public class RestExceptionHandler {

    public record ErrorResponse(String message) {
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> notFound(NotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e);
    }

    /** Includes the other business rules, e.g. a username that is taken. NotFoundException has its own handler. */
    @ExceptionHandler({EnrollmentException.class, RoomAllocationException.class, SisException.class})
    public ResponseEntity<ErrorResponse> conflict(RuntimeException e) {
        return error(HttpStatus.CONFLICT, e);
    }

    /** Another request changed the same data first, e.g. two students enrolling at the same moment. */
    @ExceptionHandler({OptimisticLockingFailureException.class, OptimisticLockException.class})
    public ResponseEntity<ErrorResponse> concurrentModification(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("The data was changed by another request, please try again"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> invalid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(message));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> integrity(DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("The data violates a uniqueness or integrity constraint"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> forbidden(AccessDeniedException e) {
        return error(HttpStatus.FORBIDDEN, e);
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, RuntimeException e) {
        return ResponseEntity.status(status).body(new ErrorResponse(e.getMessage()));
    }
}
