package ui;

import chess.ChessBoard;
import chess.ChessGame.TeamColor;
import chess.ChessPiece;
import chess.ChessPiece.PieceType;
import chess.ChessPosition;

import java.util.Objects;
import java.util.Set;

public class BoardRenderer {
    private static final String[] COL_LABELS = {"a", "b", "c", "d", "e", "f", "g", "h"};

    public static String renderBoard(ChessBoard chessBoard, TeamColor color) {
        return renderBoard(chessBoard, color, null, Set.of());
    }

    public static String renderBoard(
            ChessBoard chessBoard,
            TeamColor color,
            ChessPosition selected,
            Set<ChessPosition> targets
    ) {
        StringBuilder out = new StringBuilder();
        ChessPiece[][] board = chessBoard.getBoard();
        int rowStart = color == TeamColor.WHITE
                ? 7 : 0;
        int colStart = color == TeamColor.WHITE
                ? 0 : 7;
        int rowItr = color == TeamColor.WHITE
                ? -1 : 1;
        int colItr = color == TeamColor.WHITE
                ? 1 : -1;

        out.append("  ");

        for (int i = colStart; i >= 0 && i < board.length; i += colItr) {
            out.append("\u2003").append(COL_LABELS[i]).append("\u2003");
        }

        for (int row = rowStart; inBounds(board.length, row, color); row += rowItr) {
            out.append("\n");
            out.append(row + 1).append(" ");
            for (int col = colStart; col >= 0 && col < board.length; col += colItr) {
                ChessPiece piece = board[row][col];
                ChessPosition position = new ChessPosition(row+1, col+1);
                boolean isDark = (row + col) % 2 == 0;
                String bg;

                if (Objects.equals(selected, position)) {
                    bg = EscapeSequences.SET_BG_COLOR_GREEN;
                } else if (targets.contains(position)) {
                    bg = EscapeSequences.SET_BG_COLOR_YELLOW;
                } else {
                    bg = isDark
                            ? EscapeSequences.SET_BG_COLOR_DARK_GREY
                            : EscapeSequences.SET_BG_COLOR_LIGHT_GREY;
                }

                out.append(bg);

                if (piece == null) {
                    out.append(EscapeSequences.EMPTY);

                    continue;
                }

                PieceType pieceType = piece.getPieceType();
                TeamColor pieceColor = piece.getTeamColor();
                String textColor = pieceColor == TeamColor.WHITE
                        ? EscapeSequences.SET_TEXT_COLOR_WHITE
                        : EscapeSequences.SET_TEXT_COLOR_BLACK;

                String pieceIcon = switch (pieceType) {
                    case PieceType.PAWN -> pieceColor == TeamColor.WHITE
                            ? EscapeSequences.WHITE_PAWN
                            : EscapeSequences.BLACK_PAWN;
                    case PieceType.BISHOP -> pieceColor == TeamColor.WHITE
                            ? EscapeSequences.WHITE_BISHOP
                            : EscapeSequences.BLACK_BISHOP;
                    case PieceType.ROOK -> pieceColor == TeamColor.WHITE
                            ? EscapeSequences.WHITE_ROOK
                            : EscapeSequences.BLACK_ROOK;
                    case PieceType.KNIGHT -> pieceColor == TeamColor.WHITE
                            ? EscapeSequences.WHITE_KNIGHT
                            : EscapeSequences.BLACK_KNIGHT;
                    case PieceType.QUEEN -> pieceColor == TeamColor.WHITE
                            ? EscapeSequences.WHITE_QUEEN
                            : EscapeSequences.BLACK_QUEEN;
                    case PieceType.KING -> pieceColor == TeamColor.WHITE
                            ? EscapeSequences.WHITE_KING
                            : EscapeSequences.BLACK_KING;
                };

                out.append(textColor);
                out.append(pieceIcon);
            }

            out.append(EscapeSequences.RESET_BG_COLOR);
            out.append(EscapeSequences.RESET_TEXT_COLOR);
            out.append(" ").append(row + 1);
        }

        out.append("\n");
        out.append("  ");

        for (int i = colStart; i >= 0 && i < board.length; i += colItr) {
            out.append("\u2003").append(COL_LABELS[i]).append("\u2003");
        }

        return out.toString();
    }

    private static Boolean inBounds(int length, int index, TeamColor color) {
        if (color == TeamColor.WHITE) {
            return index+1 > 0;
        } else {
            return index < length;
        }
    }
}
