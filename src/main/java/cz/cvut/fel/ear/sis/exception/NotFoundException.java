package cz.cvut.fel.ear.sis.exception;

public class NotFoundException extends SisException {

    public NotFoundException(String what, Long id) {
        super(what + " with id " + id + " was not found");
    }
}
