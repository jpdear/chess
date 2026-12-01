package client;

import java.util.List;
import java.util.Map;

public abstract class CommandHandler {
    protected static final String INVALID_ARGS_MESSAGE =
            "Invalid number of arguments. Type 'help' to see a list of valid commands.";
    protected static final String UNKNOWN_COMMAND_MESSAGE =
            "Unknown command. Type 'help' to see a list of valid commands.";
    private static final String SESSION_EXPIRED_MESSAGE =
            "Your session has expired. Please log in again.";

    protected final ServerFacade facade;

    protected CommandHandler(ServerFacade facade) {
        this.facade = facade;
    }

    public abstract String eval(String command, List<String> args);

    protected static String errorMessage(ServerException ex, Map<ServerException.Kind, String> messages) {
        String message = messages.getOrDefault(ex.kind(), defaultMessage(ex.kind()));

        return "Error: " + message;
    }

    private static String defaultMessage(ServerException.Kind kind) {
        return switch (kind) {
            case UNAUTHORIZED -> SESSION_EXPIRED_MESSAGE;
            case UNREACHABLE -> "Could not connect to the server. Make sure it is running and try again.";
            default -> "Something went wrong. Please try again.";
        };
    }
}
