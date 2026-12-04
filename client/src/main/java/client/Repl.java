package client;

import chess.ChessGame;
import ui.BoardRenderer;
import ui.EscapeSequences;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class Repl implements ServerMessageObserver {
    private final ServerFacade facade;
    private final PreLoginCommands preLogin;
    private final InGameCommands inGame;
    private PostLoginCommands postLogin;

    public Repl(ServerFacade facade) {
        this.facade = facade;
        this.preLogin = new PreLoginCommands(facade);
        this.inGame = new InGameCommands(facade);
    }

    @Override
    public void notify(ServerMessage message) {
        System.out.println();

        ServerMessage.ServerMessageType type = message.getServerMessageType();

        switch (type) {
            case LOAD_GAME -> loadGame(message);
            case NOTIFICATION -> notification(message);
            case ERROR -> error(message);
        }

        printPrompt();
    }

    public void run() {
        System.out.println("Welcome to Chess. Type 'help' to get started.");

        Scanner scanner = new Scanner(System.in);

        while (true) {
            printPrompt();

            if (!scanner.hasNextLine()) {
                return;
            }

            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            System.out.print(EscapeSequences.ERASE_SCREEN);
            System.out.flush();

            List<String> words = Arrays.asList(input.split("\\s+"));
            String command = words.getFirst().toLowerCase();

            if (command.equals("quit")) {
                try {
                    if (facade.isInGame()) {
                        facade.leave();
                    }
                } catch (ServerException ex) {
                    System.out.println("Unable to reach the server. Make sure it is running.");
                }

                System.out.println("Goodbye!");

                return;
            }

            try {
                System.out.println(currentHandler().eval(command, words.subList(1, words.size())));
            } catch (Exception e) {
                System.out.println("Error: Something went wrong. Please restart the application.");
            }
        }
    }

    private void loadGame(ServerMessage message) {
        LoadGameMessage loadGameMessage = (LoadGameMessage) message;
        ChessGame game = loadGameMessage.getGame();

        inGame.setGame(game);
        System.out.println(BoardRenderer.renderBoard(game.getBoard(), facade.getPerspective()));
    }

    private void notification(ServerMessage message) {
        NotificationMessage notificationMessage = (NotificationMessage) message;

        System.out.println(notificationMessage.getMessage());
    }

    private void error(ServerMessage message) {
        ErrorMessage errorMessage = (ErrorMessage) message;

        System.out.println(errorMessage.getErrorMessage());
    }

    private CommandHandler currentHandler() {
        if (!facade.isLoggedIn()) {
            postLogin = null;

            return preLogin;
        } else if (facade.isInGame()) {
            return inGame;
        } else {
            if (postLogin == null) {
                postLogin = new PostLoginCommands(facade, this);
            }

            return postLogin;
        }
    }

    private void printPrompt() {
        String commandPrompt;

        if (!facade.isLoggedIn()) {
            commandPrompt = "LOGGED OUT";
        } else if (facade.isInGame()) {
            commandPrompt = "IN GAME";
        } else {
            commandPrompt = "LOGGED IN";
        }

        System.out.print("[" + commandPrompt + "] >>> ");
    }
}
