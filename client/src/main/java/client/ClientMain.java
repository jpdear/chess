package client;

import chess.ChessGame;
import model.GameSummary;
import ui.BoardRenderer;
import ui.EscapeSequences;

import java.util.*;

public class ClientMain {
    private static final String INVALID_ARGS_MESSAGE =
            "Invalid number of arguments. "
                    + "Type 'help' to see a list of valid commands.";
    private static final String UNKNOWN_COMMAND_MESSAGE = "Unknown command. "
            + "Type 'help' to see a list of valid commands.";
    private static final String INVALID_GAME_ID_MESSAGE =
            "Error: Invalid game ID. Please enter a valid ID. Type 'list' to see games.";
    private static final String SESSION_EXPIRED_MESSAGE =
            "Your session has expired. Please log in again.";
    private static boolean running = true;
    private static ArrayList<Integer> gamesList = new ArrayList<>();
    private static final Scanner SCANNER = new Scanner(System.in);
    private static final ServerFacade FACADE = new ServerFacade("http://localhost:8080");

    public static void main(String[] args) {
        System.out.println("Welcome to Chess. Type 'help' to get started.");

        while (running) {
            String stateLabel = FACADE.isLoggedIn() ? "LOGGED IN" : "LOGGED OUT";

            System.out.print("[" + stateLabel + "] >>> ");

            String input = SCANNER.nextLine();

            if (input.isBlank()) {
                continue;
            }

            System.out.print(EscapeSequences.ERASE_SCREEN);
            System.out.flush();

            String[] inputArgs = input.trim().split("//s+");

            try {
                if (FACADE.isLoggedIn()) {
                    handlePostLogin(inputArgs);
                } else {
                    handlePreLogin(inputArgs);
                }
            } catch (Exception e) {
                System.out.println("Error: Something went wrong. Please restart the application.");
            }
        }
    }

    private static void handlePreLogin(String[] args) {
        List<String> commandArgs = getCommandArgs(args);

        switch (args[0].toLowerCase()) {
            case "help" -> printPreLoginHelp();
            case "quit" -> quit();
            case "login" -> login(commandArgs);
            case "register" -> register(commandArgs);
            default -> System.out.println(UNKNOWN_COMMAND_MESSAGE);
        }
    }

    private static void handlePostLogin(String[] args) {
        List<String> commandArgs = getCommandArgs(args);

        switch (args[0].toLowerCase()) {
            case "help" -> printPostLoginHelp();
            case "create" -> createGame(commandArgs);
            case "list" -> listGames();
            case "join" -> joinGame(commandArgs);
            case "observe" -> observeGame(commandArgs);
            case "logout" -> logout();
            case "quit" -> quit();
            default -> System.out.println(UNKNOWN_COMMAND_MESSAGE);
        }
    }

    private static List<String> getCommandArgs(String[] args) {
        return new ArrayList<>(Arrays.asList(args).subList(1, args.length));
    }

    private static void printPreLoginHelp() {
        System.out.println("register <username> <password> <email> - create an account");
        System.out.println("login <username> <password> - log into an existing account");
        System.out.println("quit - exit the program");
        System.out.println("help - list valid commands");
    }

    private static void login(List<String> commandArgs) {
        if (isInvalidArgsLength(commandArgs.size(), 2)) {
            return;
        }

        System.out.println("Logging you in...");

        try {
            FACADE.login(commandArgs.get(0), commandArgs.get(1));
        } catch (ServerException ex) {
            printError(ex, Map.of(
                    ServerException.Kind.BAD_REQUEST, "Please enter both a username and password.",
                    ServerException.Kind.UNAUTHORIZED, "Incorrect username or password."
            ));

            return;
        }

        gamesList.clear();

        System.out.println("Successfully logged in!");
    }

    private static void register(List<String> commandArgs) {
        if (isInvalidArgsLength(commandArgs.size(), 3)) {
            return;
        }

        System.out.println("Creating your account...");

        try {
            FACADE.register(commandArgs.get(0), commandArgs.get(1), commandArgs.get(2));
        } catch (ServerException ex) {
            printError(ex, Map.of(
                    ServerException.Kind.BAD_REQUEST, "Please enter a username, password, and email.",
                    ServerException.Kind.ALREADY_TAKEN, "That username is already taken."
            ));

            return;
        }

        gamesList.clear();

        System.out.println("Account successfully created!");
    }

    private static void printPostLoginHelp() {
        System.out.println("create <name> - create a new game");
        System.out.println("list - list all games");
        System.out.println("join <ID> [WHITE|BLACK] - join a game");
        System.out.println("observe <ID> - observe a game");
        System.out.println("logout - logout from current session");
        System.out.println("quit - exit the program");
        System.out.println("help - list valid commands");
    }

    private static void createGame(List<String> commandArgs) {
        if (isInvalidArgsLength(commandArgs.size(), 1)) {
            return;
        }

        System.out.println("Creating game...");

        try {
            FACADE.createGame(commandArgs.getFirst());
        } catch (ServerException ex) {
            printError(ex, Map.of(
                    ServerException.Kind.BAD_REQUEST, "Please enter a game name."
            ));

            return;
        }

        System.out.println("Game successfully created!");
    }

    private static void listGames() {
        List<GameSummary> games;

        try {
            games = FACADE.listGames();
        } catch (ServerException ex) {
            printError(ex, Map.of());

            return;
        }

        gamesList.clear();

        System.out.println("All Games:");

        for (int i = 0; i < games.size(); i++) {
            GameSummary game = games.get(i);

            gamesList.add(game.gameID());

            String whiteName = game.whiteUsername() != null ? game.whiteUsername() : "N/A";
            String blackName = game.blackUsername() != null ? game.blackUsername() : "N/A";

            System.out.println(i+1 + ". " + game.gameName() + " - WHITE: " + whiteName + ", BLACK: " + blackName);
        }
    }

    private static void joinGame(List<String> commandArgs) {
        if (isInvalidArgsLength(commandArgs.size(), 2)) {
            return;
        }

        Integer gameID = getGameID(commandArgs.getFirst());

        if (gameID == null) {
            return;
        }

        ChessGame.TeamColor teamColor = parseColor(commandArgs.get(1));

        if (teamColor == null) {
            System.out.println("Error: Please choose WHITE or BLACK");

            return;
        }

        System.out.println("Joining game...");

        try {
            FACADE.joinGame(gameID, teamColor);
        } catch (ServerException ex) {
            printError(ex, Map.of(
                    ServerException.Kind.BAD_REQUEST, "That game no longer exists. Type 'list' to refresh.",
                    ServerException.Kind.ALREADY_TAKEN, "That color is already taken for this game."
            ));

            return;
        }

        System.out.println("Success!");

        BoardRenderer.renderBoard(new ChessGame().getBoard(), teamColor);
    }

    private static void observeGame(List<String> commandArgs) {
        if (isInvalidArgsLength(commandArgs.size(), 1)) {
            return;
        }

        Integer gameID = getGameID(commandArgs.getFirst());

        if (gameID == null) {
            return;
        }

        System.out.println("Observing game...");

        BoardRenderer.renderBoard(new ChessGame().getBoard(), ChessGame.TeamColor.WHITE);
    }

    private static void logout() {
        System.out.println("Logging you out...");

        try {
            FACADE.logout();
        } catch (ServerException ex) {
            printError(ex, Map.of());

            return;
        }

        gamesList.clear();

        System.out.println("Successfully logged out.");
    }

    private static void quit() {
        System.out.println("Goodbye!");

        running = false;
    }

    private static boolean isInvalidArgsLength(int size, int requiredArgs) {
        if (size != requiredArgs) {
            System.out.println(INVALID_ARGS_MESSAGE);

            return true;
        }

        return false;
    }

    private static Integer getGameID(String arg) {
        try {
            int requestedID = Integer.parseInt(arg);

            if (requestedID < 1 || requestedID > gamesList.size()) {
                System.out.println(INVALID_GAME_ID_MESSAGE);

                return null;
            }

            return gamesList.get(requestedID - 1);
        } catch (NumberFormatException e) {
            System.out.println(INVALID_GAME_ID_MESSAGE);

            return null;
        }
    }

    private static ChessGame.TeamColor parseColor(String args) {
        return switch (args.toUpperCase()) {
            case "WHITE" -> ChessGame.TeamColor.WHITE;
            case "BLACK" -> ChessGame.TeamColor.BLACK;
            default -> null;
        };
    }

    private static void printError(ServerException ex, Map<ServerException.Kind, String> messages) {
        String message = messages.getOrDefault(ex.kind(), defaultMessage(ex.kind()));

        System.out.println("Error: " + message);
    }

    private static String defaultMessage(ServerException.Kind kind) {
        return switch (kind) {
            case UNAUTHORIZED -> SESSION_EXPIRED_MESSAGE;
            case UNREACHABLE -> "Could not connect to the server. Make sure it is running and try again.";
            default -> "Something went wrong. Please try again";
        };
    }
}
