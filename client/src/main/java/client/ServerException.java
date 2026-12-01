package client;

public class ServerException extends Exception {
    public enum Kind {
        BAD_REQUEST,
        UNAUTHORIZED,
        ALREADY_TAKEN,
        SERVER_ERROR,
        UNREACHABLE
    }

    private final Kind kind;

    public ServerException(Kind kind, String message) {
        super(message);

        this.kind = kind;
    }

    public ServerException(Kind kind, String message, Throwable cause) {
        super(message, cause);

        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
