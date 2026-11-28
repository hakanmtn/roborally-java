package io.github.hakanmtn.roborally.model.board;

import java.util.Objects;

public record BoardDefinition(Board board, int width, int height) {

  public BoardDefinition {
    Objects.requireNonNull(board, "Board must not be null");

    if (width <= 0) throw new IllegalArgumentException("Board width must be positive");
    if (height <= 0) throw new IllegalArgumentException("Board height must be positive");
  }
}
