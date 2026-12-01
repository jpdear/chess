package dataaccess;

public class DuplicateKeyException extends DataAccessException {
    public DuplicateKeyException(String message) {
        super(message);
    }

    public DuplicateKeyException(String message, Throwable ex) {
        super(message, ex);
    }
}
