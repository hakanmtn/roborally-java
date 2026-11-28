package io.github.hakanmtn.roborally.model.board;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BoardDefinitionTest {

  @Test
  void preservesBoardAndDimensions() {
    Board board = new Board();

    BoardDefinition definition = new BoardDefinition(board, 3, 2);

    assertSame(board, definition.board());
    assertEquals(3, definition.width());
    assertEquals(2, definition.height());
  }

  @Test
  void rejectsNullBoard() {
    assertThrows(NullPointerException.class, () -> new BoardDefinition(null, 3, 2));
  }

  @Test
  void rejectsNonPositiveDimensions() {

    Board board = new Board();

    assertThrows(IllegalArgumentException.class, () -> new BoardDefinition(board, 0, 2));
    assertThrows(IllegalArgumentException.class, () -> new BoardDefinition(board, -1, 2));
    assertThrows(IllegalArgumentException.class, () -> new BoardDefinition(board, 3, 0));
    assertThrows(IllegalArgumentException.class, () -> new BoardDefinition(board, 3, -1));
  }
}
