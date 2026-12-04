package model;

import chess.ChessGame;

public record GameData(
        int gameID,
        String whiteUsername,
        String blackUsername,
        String gameName,
        ChessGame game
) {
    public GameData(int gameID, String gameName, ChessGame game) {
        this(gameID, null, null, gameName, game);
    }

    public ChessGame.TeamColor colorForUsername(String username) {
        if (username.equals(whiteUsername)) {
            return ChessGame.TeamColor.WHITE;
        } else if (username.equals(blackUsername)) {
            return ChessGame.TeamColor.BLACK;
        }

        return null;
    }

    public String usernameForColor(ChessGame.TeamColor color) {
        if (color == ChessGame.TeamColor.WHITE) {
            return whiteUsername;
        } else if (color == ChessGame.TeamColor.BLACK) {
            return blackUsername;
        }

        return null;
    }

    public GameData withoutPlayer(ChessGame.TeamColor color) {
        if (color == ChessGame.TeamColor.WHITE) {
            return new GameData(
                    gameID(),
                    null,
                    blackUsername(),
                    gameName(),
                    game()
            );
        } else if (color == ChessGame.TeamColor.BLACK) {
            return new GameData(
                    gameID(),
                    whiteUsername(),
                    null,
                    gameName(),
                    game()
            );
        }

        return this;
    }
}
