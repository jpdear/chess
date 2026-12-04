package client;

import chess.ChessGame;
import model.GameSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Commands available after the user logs in. Remembers the numbered game
 * list from the last 'list' command, so users can type "join 1" instead of
 * a server game ID.
 */
public class PostLoginCommands extends CommandHandler {
    private static final String INVALID_GAME_NUMBER_MESSAGE =
            "Error: Invalid game ID. Please enter a valid ID. Type 'list' to see games.";

    private final List<Integer> listedGameIDs = new ArrayList<>();
    private final ServerMessageObserver observer;

    public PostLoginCommands(ServerFacade facade, ServerMessageObserver observer) {
        super(facade);

        this.observer = observer;
    }

    @Override
    public String eval(String command, List<String> args) {
        return switch (command) {
            case "help" -> help();
            case "create" -> createGame(args);
            case "list" -> listGames(args);
            case "join" -> joinGame(args);
            case "observe" -> observeGame(args);
            case "logout" -> logout(args);
            default -> UNKNOWN_COMMAND_MESSAGE;
        };
    }

    private String help() {
        return """
                create <name> - create a new game
                list - list all games
                join <ID> [WHITE|BLACK] - join a game
                observe <ID> - observe a game
                logout - logout from current session
                quit - exit the program
                help - list valid commands""";
    }

    private String createGame(List<String> args) {
        if (args.size() != 1) {
            return INVALID_ARGS_MESSAGE;
        }

        try {
            facade.createGame(args.getFirst());
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of(
                    ServerException.Kind.BAD_REQUEST, "Please enter a game name."
            ));
        }

        return "Game successfully created!";
    }

    private String listGames(List<String> args) {
        if (!args.isEmpty()) {
            return INVALID_ARGS_MESSAGE;
        }

        List<GameSummary> games;

        try {
            games = facade.listGames();
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of());
        }

        listedGameIDs.clear();
        StringBuilder out = new StringBuilder("All Games:");

        for (int i = 0; i < games.size(); i++) {
            GameSummary game = games.get(i);

            listedGameIDs.add(game.gameID());

            out.append("\n").append(i + 1).append(". ").append(game.gameName())
                    .append(" - WHITE: ").append(nameOrNone(game.whiteUsername()))
                    .append(", BLACK: ").append(nameOrNone(game.blackUsername()));
        }

        return out.toString();
    }

    private String joinGame(List<String> args) {
        if (args.size() != 2) {
            return INVALID_ARGS_MESSAGE;
        }

        Integer gameID = gameIDFor(args.get(0));

        if (gameID == null) {
            return INVALID_GAME_NUMBER_MESSAGE;
        }

        ChessGame.TeamColor color = parseColor(args.get(1));

        if (color == null) {
            return "Error: Please choose WHITE or BLACK.";
        }

        try {
            facade.joinGame(gameID, color);
            facade.connect(gameID, color, observer);
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of(
                    ServerException.Kind.BAD_REQUEST, "That game no longer exists. Type 'list' to refresh.",
                    ServerException.Kind.ALREADY_TAKEN, "That color is already taken for this game."
            ));
        }

        return String.format("Joined game as %s", color.toString().toLowerCase());
    }

    private String observeGame(List<String> args) {
        if (args.size() != 1) {
            return INVALID_ARGS_MESSAGE;
        }

        Integer gameID = gameIDFor(args.getFirst());

        if (gameID == null) {
            return INVALID_GAME_NUMBER_MESSAGE;
        }

        try {
            facade.connect(gameID, null, observer);
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of());
        }

        return "Observing game...";
    }

    private String logout(List<String> args) {
        if (!args.isEmpty()) {
            return INVALID_ARGS_MESSAGE;
        }

        try {
            facade.logout();
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of());
        }

        return "Successfully logged out.";
    }

    /**
     * Turns the number the user typed (from the last 'list') into a server game ID.
     *
     * @return the game ID, or null if the number isn't on the list
     */
    private Integer gameIDFor(String number) {
        try {
            int index = Integer.parseInt(number) - 1;

            if (index < 0 || index >= listedGameIDs.size()) {
                return null;
            }

            return listedGameIDs.get(index);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static ChessGame.TeamColor parseColor(String color) {
        return switch (color.toUpperCase()) {
            case "WHITE" -> ChessGame.TeamColor.WHITE;
            case "BLACK" -> ChessGame.TeamColor.BLACK;
            default -> null;
        };
    }

    private static String nameOrNone(String username) {
        return username != null ? username : "N/A";
    }
}
