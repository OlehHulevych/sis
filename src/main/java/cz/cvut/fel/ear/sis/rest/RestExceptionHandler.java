package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.exception.EnrollmentException;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.exception.RoomAllocationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps business exceptions to HTTP status codes. */
@RestControllerAdvice
public class RestExceptionHandler {

    public record ErrorResponse(String message) {
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> notFound(NotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler({EnrollmentException.class, RoomAllocationException.class})
    public ResponseEntity<ErrorResponse> conflict(RuntimeException e) {
        return error(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> forbidden(AccessDeniedException e) {
        return error(HttpStatus.FORBIDDEN, e);
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, RuntimeException e) {
        return ResponseEntity.status(status).body(new ErrorResponse(e.getMessage()));
    }
}
