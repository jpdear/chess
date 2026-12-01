package client;

import java.util.List;
import java.util.Map;

/**
 * Commands available before the user logs in.
 */
public class PreLoginCommands extends CommandHandler {
    public PreLoginCommands(ServerFacade facade) {
        super(facade);
    }

    @Override
    public String eval(String command, List<String> args) {
        return switch (command) {
            case "help" -> help();
            case "login" -> login(args);
            case "register" -> register(args);
            default -> UNKNOWN_COMMAND_MESSAGE;
        };
    }

    private String help() {
        return """
                register <username> <password> <email> - create an account
                login <username> <password> - log into an existing account
                quit - exit the program
                help - list valid commands""";
    }

    private String login(List<String> args) {
        if (args.size() != 2) {
            return INVALID_ARGS_MESSAGE;
        }

        try {
            facade.login(args.get(0), args.get(1));
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of(
                    ServerException.Kind.BAD_REQUEST, "Please enter both a username and password.",
                    ServerException.Kind.UNAUTHORIZED, "Incorrect username or password."
            ));
        }

        return "Successfully logged in!";
    }

    private String register(List<String> args) {
        if (args.size() != 3) {
            return INVALID_ARGS_MESSAGE;
        }

        try {
            facade.register(args.get(0), args.get(1), args.get(2));
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of(
                    ServerException.Kind.BAD_REQUEST, "Please enter a username, password, and email.",
                    ServerException.Kind.ALREADY_TAKEN, "That username is already taken."
            ));
        }

        return "Account successfully created!";
    }
}
