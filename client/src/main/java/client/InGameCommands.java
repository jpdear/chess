package client;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import ui.BoardRenderer;

import java.util.List;
import java.util.Map;

public class InGameCommands extends CommandHandler {
    private volatile ChessGame game;
    private boolean confirmingResign;

    public InGameCommands(ServerFacade facade) {
        super(facade);
    }

    @Override
    public String eval(String command, List<String> args) {
        try {
            if (confirmingResign) {
                confirmingResign = false;

                if (command.equalsIgnoreCase("yes")) {
                    facade.resign();

                    return "";
                } else {
                    return "Resign cancelled";
                }
            }

            return switch (command) {
                case "help" -> help();
                case "move" -> move(args);
                case "highlight" -> highlight(args);
                case "redraw" -> redraw();
                case "resign" -> resign();
                case "leave" -> leave();
                default -> UNKNOWN_COMMAND_MESSAGE;
            };
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of());
        }
    }

    public ChessGame getGame() {
        return game;
    }

    public void setGame(ChessGame game) {
        this.game = game;
    }

    private String help() {
        return """
                move <start_position> <end_position> [promotion_piece] - move a piece (move e7 e8 queen)
                highlight <position> - highlight legal moves for the given piece
                redraw - redraw the board
                resign - forfeits the game. requires user confirmation
                leave - leave the game
                help - list valid commands""";
    }

    private String redraw() {
        ChessGame current = game;

        if (current == null) {
            return "The board hasn't loaded yet";
        }

        return BoardRenderer.renderBoard(current.getBoard(), facade.getPerspective());
    }

    private String highlight(List<String> args) {
        return "";
    }

    private String leave() {
        try {
            facade.leave();
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of());
        }

        game = null;

        return "You left the game.";
    }

    private String move(List<String> args) {
        if (args.size() < 2 || args.size() > 3) {
            return INVALID_ARGS_MESSAGE;
        }

        ChessPosition from = ChessPosition.fromString(args.getFirst());
        ChessPosition to = ChessPosition.fromString(args.get(1));

        if (from == null || to == null) {
            return "Error: Invalid square. Use a format like 'e2'";
        }

        String promotion = args.size() == 3
                ? args.get(2)
                : null;

        try {
            ChessPiece.PieceType pieceType = promotion == null
                    ? null
                    : ChessPiece.PieceType.valueOf(promotion.toUpperCase());
            ChessMove move = new ChessMove(from, to, pieceType);

            facade.makeMove(move);
        } catch (IllegalArgumentException ex) {
            return "Error: Please enter a valid piece type";
        } catch (ServerException ex) {
            return errorMessage(ex, Map.of());
        }

        return "";
    }

    private String resign() {
        confirmingResign = true;

        return "Are you sure you want to resign? (yes/no)";
    }
}
