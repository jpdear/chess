package result;

import model.GameSummary;

import java.util.Collection;

public record ListGamesResult(Collection<GameSummary> games) {
}
