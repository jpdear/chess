package chess;

import java.util.*;

/**
 * A chessboard that can hold and rearrange chess pieces.
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessBoard {
    private static final int BOARD_SIZE = 8;
    private static final int MIN_INDEX = 1;
    private ChessPiece[][] board = new ChessPiece[BOARD_SIZE][BOARD_SIZE];
    private static final Map<List<Integer>, ChessPiece> STANDARD_LAYOUT = Map.ofEntries(
        Map.entry(List.of(8, 1), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.ROOK)),
        Map.entry(List.of(8, 2), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.KNIGHT)),
        Map.entry(List.of(8, 3), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.BISHOP)),
        Map.entry(List.of(8, 4), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.QUEEN)),
        Map.entry(List.of(8, 5), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.KING)),
        Map.entry(List.of(8, 6), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.BISHOP)),
        Map.entry(List.of(8, 7), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.KNIGHT)),
        Map.entry(List.of(8, 8), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.ROOK)),
        Map.entry(List.of(7, 1), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(7, 2), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(7, 3), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(7, 4), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(7, 5), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(7, 6), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(7, 7), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(7, 8), new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(2, 1), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(2, 2), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(2, 3), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(2, 4), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(2, 5), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(2, 6), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(2, 7), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(2, 8), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN)),
        Map.entry(List.of(1, 1), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.ROOK)),
        Map.entry(List.of(1, 2), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.KNIGHT)),
        Map.entry(List.of(1, 3), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.BISHOP)),
        Map.entry(List.of(1, 4), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.QUEEN)),
        Map.entry(List.of(1, 5), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.KING)),
        Map.entry(List.of(1, 6), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.BISHOP)),
        Map.entry(List.of(1, 7), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.KNIGHT)),
        Map.entry(List.of(1, 8), new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.ROOK))
    );

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        ChessBoard that = (ChessBoard) o;

        return Arrays.deepEquals(board, that.board);
    }

    @Override
    public int hashCode() {
        return Arrays.deepHashCode(board);
    }

    @Override
    public String toString() {
        return String.format("ChessBoard%s", hashCode());
    }

    public static int getBoardSize() {
        return BOARD_SIZE;
    }

    public static int getMinIndex() {
        return MIN_INDEX;
    }

    /**
     * Adds a chess piece to the chessboard
     *
     * @param position where to add the piece to
     * @param piece    the piece to add
     */
    public void addPiece(ChessPosition position, ChessPiece piece) {
        int row = position.getRow();
        int col = position.getColumn();

        board[row-1][col-1] = piece;
    }

    public void clearPosition(ChessPosition position) {
        int row = position.getRow();
        int col = position.getColumn();

        board[row-1][col-1] = null;
    }

    /**
     * Gets a chess piece on the chessboard
     *
     * @param position The position to get the piece from
     * @return Either the piece at the position, or null if no piece is at that
     * position
     */
    public ChessPiece getPiece(ChessPosition position) {
        int row = position.getRow();
        int col = position.getColumn();

        return board[row-1][col-1];
    }

    public ChessPiece[][] getBoard() {
        ChessPiece[][] copy = new ChessPiece[BOARD_SIZE][BOARD_SIZE];

        for (int i = 0; i < BOARD_SIZE; i++) {
            copy[i] = Arrays.copyOf(board[i], BOARD_SIZE);
        }

        return copy;
    }

    public ChessBoard copy() {
        ChessBoard copy = new ChessBoard();
        copy.board = getBoard();

        return copy;
    }

    public void movePiece(ChessMove move) {
        ChessPiece piece = getPiece(move.getStartPosition());
        ChessPiece.PieceType promotion = move.getPromotionPiece();

        if (promotion != null) {
            piece = new ChessPiece(piece.getTeamColor(), promotion);
        }

        clearPosition(move.getStartPosition());
        addPiece(move.getEndPosition(), piece);
    }

    /**
     * Sets the board to the default starting board
     * (How the game of chess normally starts)
     */
    public void resetBoard() {
        for (ChessPiece[] chessPieces : board) {
            Arrays.fill(chessPieces, null);
        }

        for (Map.Entry<List<Integer>, ChessPiece> entry : STANDARD_LAYOUT.entrySet()) {
            List<Integer> coord = entry.getKey();
            ChessPosition pos = new ChessPosition(coord.get(0), coord.get(1));
            addPiece(pos, entry.getValue());
        }
    }

    public List<ChessPosition> positionsOf(ChessGame.TeamColor team) {
        List<ChessPosition> positions = new ArrayList<>();

        for (int row = MIN_INDEX; row <= BOARD_SIZE; row++) {
            for (int col = MIN_INDEX; col <= BOARD_SIZE; col++) {
                ChessPosition position = new ChessPosition(row, col);
                ChessPiece piece = getPiece(position);

                if (piece != null && piece.getTeamColor() == team) {
                    positions.add(position);
                }
            }
        }

        return positions;
    }

    public ChessPosition getKingPosition(ChessGame.TeamColor color) {
        for (ChessPosition position : positionsOf(color)) {
            if (getPiece(position).getPieceType() == ChessPiece.PieceType.KING) {
                return position;
            }
        }

        return null;
    }

    public boolean isKingAttacked(ChessGame.TeamColor team) {
        ChessPosition kingPos = getKingPosition(team);

        return kingPos != null && isAttacked(kingPos, team.opponent());
    }

    private boolean isAttacked(ChessPosition position, ChessGame.TeamColor attacker) {
        for (ChessPosition from : positionsOf(attacker)) {
            for (ChessMove move : getPiece(from).pieceMoves(this, from)) {
                if (move.getEndPosition().equals(position)) {
                    return true;
                }
            }
        }

        return false;
    }
}
