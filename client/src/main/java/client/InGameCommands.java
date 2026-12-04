package client;

import chess.ChessGame;

import java.util.List;

public class InGameCommands extends CommandHandler {
    private volatile ChessGame game;

    public InGameCommands(ServerFacade facade) {
        super(facade);
    }

    @Override
    public String eval(String command, List<String> args) {
        return UNKNOWN_COMMAND_MESSAGE;
    }

    public ChessGame getGame() {
        return game;
    }

    public void setGame(ChessGame game) {
        this.game = game;
    }
}
