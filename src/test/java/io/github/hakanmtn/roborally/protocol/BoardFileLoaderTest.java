package io.github.hakanmtn.roborally.protocol;

import static org.junit.jupiter.api.Assertions.*;

import io.github.hakanmtn.roborally.model.Position;
import io.github.hakanmtn.roborally.model.board.BoardDefinition;
import io.github.hakanmtn.roborally.model.board.Cell;
import java.io.IOException;
import org.junit.jupiter.api.Test;

public class BoardFileLoaderTest {

  @Test
  void loadsBoardFromClasspathResource() throws IOException {
    BoardDefinition definition = new BoardFileLoader().load("/maps/single-empty-cell.json");

    assertEquals(1, definition.width());
    assertEquals(1, definition.height());

    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals("4A", cell.getBoardName());
    assertTrue(cell.getElements().isEmpty());
  }

  @Test
  void rejectsMissingBoardResource() {
    BoardFileLoader loader = new BoardFileLoader();

    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> loader.load("/maps/does-not-exist.json"));

    assertEquals("Board resource not found: /maps/does-not-exist.json", exception.getMessage());
  }

  @Test
  void rejectsBoardResourceWhoseRootIsNotAnArray() {
    BoardFileLoader loader = new BoardFileLoader();

    assertThrows(IllegalArgumentException.class, () -> loader.load("/maps/not-an-array.json"));
  }

  @Test
  void rejectsMalformedBoardResource() {
    BoardFileLoader loader = new BoardFileLoader();

    assertThrows(IllegalArgumentException.class, () -> loader.load("/maps/malformed.json"));
  }

  @Test
  void rejectsInvalidBoardDataFromResource() {
    BoardFileLoader loader = new BoardFileLoader();

    IllegalArgumentException exception =
        assertThrows(IllegalArgumentException.class, () -> loader.load("/maps/invalid-laser.json"));

    assertEquals("Laser count must be an integer within the int range", exception.getMessage());
  }

  @Test
  void loadsUniversityMapFromResource() throws IOException {
    BoardFileLoader loader = new BoardFileLoader();

    BoardDefinition definition = loader.loadUniversityMap("/maps/DizzyHighway.json");

    assertEquals(13, definition.width());
    assertEquals(10, definition.height());
  }
}
