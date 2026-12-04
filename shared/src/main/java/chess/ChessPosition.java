package chess;

import java.util.Objects;

/**
 * Represents a single square position on a chess board
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessPosition {

    private final int row;
    private final int col;

    public ChessPosition(int row, int col) {
        if (!isValidPosition(row, col)) {
            throw new IllegalArgumentException("Invalid coordinates");
        }

        this.row = row;
        this.col = col;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        ChessPosition that = (ChessPosition) o;

        return row == that.row && col == that.col;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }

    @Override
    public String toString() {
        return String.format("%s%s", (char) ('a' + col - 1), row);
    }

    public static ChessPosition fromString(String command) {
        if (command.length() != 2) {
            return null;
        }

        int row = Character.getNumericValue(command.charAt(1));
        int col = Character.toLowerCase(command.charAt(0)) - 'a' + 1;

        if (!isValidPosition(row, col)) {
            return null;
        }

        return new ChessPosition(row, col);
    }

    public static boolean isValidPosition(int row, int col) {
        int size = ChessBoard.getBoardSize();
        int min = ChessBoard.getMinIndex();

        if (row > size || row < min) {
            return false;
        }

        if (col > size || col < min) {
            return false;
        }

        return true;
    }

    /**
     * @return which row this position is in
     * 1 codes for the bottom row
     */
    public int getRow() {
        return row;
    }

    /**
     * @return which column this position is in
     * 1 codes for the left column
     */
    public int getColumn() {
        return col;
    }
}
