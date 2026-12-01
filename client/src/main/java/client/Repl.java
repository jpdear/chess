package client;

import ui.EscapeSequences;

import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class Repl {
    private final ServerFacade facade;
    private final PreLoginCommands preLogin;
    private PostLoginCommands postLogin;

    public Repl(ServerFacade facade) {
        this.facade = facade;
        this.preLogin = new PreLoginCommands(facade);
    }

    public void run() {
        System.out.println("Welcome to Chess. Type 'help' to get started.");

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("[" + (facade.isLoggedIn() ? "LOGGED IN" : "LOGGED OUT") + "] >>> ");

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

    private CommandHandler currentHandler() {
        if (!facade.isLoggedIn()) {
            postLogin = null;

            return preLogin;
        }

        if (postLogin == null) {
            postLogin = new PostLoginCommands(facade);
        }

        return postLogin;
    }
}
