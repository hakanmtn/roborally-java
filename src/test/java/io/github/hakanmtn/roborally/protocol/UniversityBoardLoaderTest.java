package io.github.hakanmtn.roborally.protocol;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import io.github.hakanmtn.roborally.model.Direction;
import io.github.hakanmtn.roborally.model.Position;
import io.github.hakanmtn.roborally.model.board.BoardDefinition;
import io.github.hakanmtn.roborally.model.board.Cell;
import io.github.hakanmtn.roborally.model.board.element.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UniversityBoardLoaderTest {

  @Test
  void loadsEmptyCellAtExplicitCoordinates() {
    JsonArray mapData =
        JsonParser.parseString(
                """
            [
              {
                "type": "Empty",
                "x": 2,
                "y": 1,
                "isOnBoard": "A"
              }
            ]
            """)
            .getAsJsonArray();

    BoardDefinition definition = new UniversityBoardLoader().load(mapData);

    assertEquals(3, definition.width());
    assertEquals(2, definition.height());

    Cell cell = definition.board().getCell(new Position(2, 1));

    assertNotNull(cell);
    assertEquals("A", cell.getBoardName());
    assertTrue(cell.getElements().isEmpty());

    assertNull(definition.board().getCell(new Position(0, 0)));
  }

  @Test
  void loadsStartPointAtExplicitCoordinates() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "StartPoint",
            "x": 1,
            "y": 2,
            "isOnBoard": "A"
          }
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new UniversityBoardLoader().load(mapData);

    assertEquals(2, definition.width());
    assertEquals(3, definition.height());

    Cell cell = definition.board().getCell(new Position(1, 2));

    assertNotNull(cell);
    assertEquals("A", cell.getBoardName());
    assertEquals(1, cell.getElements().size());
    assertInstanceOf(StartPoint.class, cell.getElements().get(0));
  }

  @Test
  void groupsElementsAtSameCoordinatesIntoCell() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "StartPoint",
            "x": 1,
            "y": 0,
            "isOnBoard": "A"
          },
          {
            "type": "Wall",
            "x": 1,
            "y": 0,
            "isOnBoard": "A",
            "orientations": ["top"]
          }
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new UniversityBoardLoader().load(mapData);

    Cell cell = definition.board().getCell(new Position(1, 0));

    assertNotNull(cell);
    assertEquals("A", cell.getBoardName());
    assertEquals(2, cell.getElements().size());

    assertInstanceOf(StartPoint.class, cell.getElements().get(0));

    Wall wall = assertInstanceOf(Wall.class, cell.getElements().get(1));

    assertEquals(Set.of(Direction.NORTH), wall.getBlockedEdges());
  }

  @Test
  void rejectsFractionalCoordinate() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "Empty",
            "x": 1.5,
            "y": 0,
            "isOnBoard": "A"
          }
        ]
        """)
            .getAsJsonArray();

    assertThrows(IllegalArgumentException.class, () -> new UniversityBoardLoader().load(mapData));
  }

  @Test
  void rejectsNegativeCoordinate() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "Empty",
            "x": -1,
            "y": 0,
            "isOnBoard": "A"
          }
        ]
        """)
            .getAsJsonArray();

    assertThrows(IllegalArgumentException.class, () -> new UniversityBoardLoader().load(mapData));
  }

  @Test
  void preservesOriginalMapDataWhenLoading() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "StartPoint",
            "x": 1,
            "y": 0,
            "isOnBoard": "A"
          }
        ]
        """)
            .getAsJsonArray();

    JsonArray original = mapData.deepCopy();

    new UniversityBoardLoader().load(mapData);

    assertEquals(original, mapData);
  }

  @Test
  void loadsLaserUsingCountFromMatchingLaserLine() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "LaserLine",
            "x": 1,
            "y": 0,
            "isOnBoard": "5B",
            "count": 2,
            "orientations": ["bottom"]
          },
          {
            "type": "Laser",
            "x": 1,
            "y": 1,
            "isOnBoard": "5B",
            "orientations": ["top"]
          }
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new UniversityBoardLoader().load(mapData);

    Cell sourceCell = definition.board().getCell(new Position(1, 1));

    assertNotNull(sourceCell);
    assertEquals(1, sourceCell.getElements().size());

    Laser laser = assertInstanceOf(Laser.class, sourceCell.getElements().get(0));

    assertEquals(Direction.NORTH, laser.getFiringDirection());
    assertEquals(2, laser.getBeamCount());

    Cell beamCell = definition.board().getCell(new Position(1, 0));

    assertNotNull(beamCell);
    assertTrue(beamCell.getElements().isEmpty());
  }

  @Test
  void rejectsLaserWithoutMatchingLaserLine() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "Laser",
            "x": 1,
            "y": 1,
            "isOnBoard": "5B",
            "orientations": ["top"]
          }
        ]
        """)
            .getAsJsonArray();

    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> new UniversityBoardLoader().load(mapData));

    assertEquals("No matching LaserLine for laser at (1, 1)", exception.getMessage());
  }

  @Test
  void rejectsLaserLineThatDoesNotPointBackToSource() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "Laser",
            "x": 1,
            "y": 1,
            "isOnBoard": "5B",
            "orientations": ["top"]
          },
          {
            "type": "LaserLine",
            "x": 1,
            "y": 0,
            "isOnBoard": "5B",
            "count": 1,
            "orientations": ["right"]
          }
        ]
        """)
            .getAsJsonArray();

    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> new UniversityBoardLoader().load(mapData));

    assertEquals("No matching LaserLine for laser at (1, 1)", exception.getMessage());
  }

  @Test
  void preservesWallOnLaserLineCell() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "Laser",
            "x": 1,
            "y": 1,
            "isOnBoard": "5B",
            "orientations": ["top"]
          },
          {
            "type": "LaserLine",
            "x": 1,
            "y": 0,
            "isOnBoard": "5B",
            "count": 1,
            "orientations": ["bottom"]
          },
          {
            "type": "Wall",
            "x": 1,
            "y": 0,
            "isOnBoard": "5B",
            "orientations": ["top"]
          }
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new UniversityBoardLoader().load(mapData);

    Cell beamCell = definition.board().getCell(new Position(1, 0));

    assertNotNull(beamCell);
    assertEquals(1, beamCell.getElements().size());

    Wall wall = assertInstanceOf(Wall.class, beamCell.getElements().get(0));

    assertEquals(Set.of(Direction.NORTH), wall.getBlockedEdges());
  }

  @Test
  void rejectsMultipleMatchingLaserLines() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "Laser",
            "x": 1,
            "y": 1,
            "isOnBoard": "5B",
            "orientations": ["top"]
          },
          {
            "type": "LaserLine",
            "x": 1,
            "y": 0,
            "isOnBoard": "5B",
            "count": 1,
            "orientations": ["bottom"]
          },
          {
            "type": "LaserLine",
            "x": 1,
            "y": 0,
            "isOnBoard": "5B",
            "count": 2,
            "orientations": ["bottom"]
          }
        ]
        """)
            .getAsJsonArray();

    assertThrows(IllegalArgumentException.class, () -> new UniversityBoardLoader().load(mapData));
  }

  @Test
  void rejectsMatchingLaserLineWithoutCount() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "Laser",
            "x": 1,
            "y": 1,
            "isOnBoard": "5B",
            "orientations": ["top"]
          },
          {
            "type": "LaserLine",
            "x": 1,
            "y": 0,
            "isOnBoard": "5B",
            "orientations": ["bottom"]
          }
        ]
        """)
            .getAsJsonArray();

    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> new UniversityBoardLoader().load(mapData));

    assertEquals("LaserLine count is required", exception.getMessage());
  }

  @Test
  void rejectsLaserWithoutOrientations() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "Laser",
            "x": 1,
            "y": 1,
            "isOnBoard": "5B"
          }
        ]
        """)
            .getAsJsonArray();

    assertThrows(IllegalArgumentException.class, () -> new UniversityBoardLoader().load(mapData));
  }

  @Test
  void loadsRightFacingLaserWhenSourceAppearsBeforeLaserLine() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "Laser",
            "x": 1,
            "y": 0,
            "isOnBoard": "5B",
            "orientations": ["right"]
          },
          {
            "type": "LaserLine",
            "x": 2,
            "y": 0,
            "isOnBoard": "5B",
            "count": 1,
            "orientations": ["left"]
          }
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new UniversityBoardLoader().load(mapData);

    Cell cell = definition.board().getCell(new Position(1, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    Laser laser = assertInstanceOf(Laser.class, cell.getElements().get(0));

    assertEquals(Direction.EAST, laser.getFiringDirection());
    assertEquals(1, laser.getBeamCount());
  }

  @Test
  void rejectsLaserLineWithoutMatchingLaserSource() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "type": "LaserLine",
            "x": 1,
            "y": 0,
            "isOnBoard": "5B",
            "count": 1,
            "orientations": ["bottom"]
          }
        ]
        """)
            .getAsJsonArray();

    assertThrows(IllegalArgumentException.class, () -> new UniversityBoardLoader().load(mapData));
  }

  @Test
  void loadsEnergySpaceWithOneInitialCubeCountIsMissing() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "x": 0,
            "y": 0,
            "type": "EnergySpace",
            "isOnBoard": "5B"
          }
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new UniversityBoardLoader().load(mapData);
    Cell cell = definition.board().getCell(new Position(0, 0));
    assertNotNull(cell);

    EnergySpace energySpace = assertInstanceOf(EnergySpace.class, cell.getElements().get(0));

    assertEquals(1, energySpace.getCount());
  }

  @Test
  void preservesExplicitEnergySpaceCount() {
    JsonArray mapData =
        JsonParser.parseString(
                """
        [
          {
            "x": 0,
            "y": 0,
            "type": "EnergySpace",
            "isOnBoard": "5B",
            "count": 0
          }
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new UniversityBoardLoader().load(mapData);

    Cell cell = definition.board().getCell(new Position(0, 0));
    assertNotNull(cell);

    EnergySpace energySpace = assertInstanceOf(EnergySpace.class, cell.getElements().get(0));
    assertEquals(0, energySpace.getCount());
  }

  @Test
  void loadsDizzyHighwayWithExpectedDimensionsAndElements() throws IOException {
    try (InputStream stream = getClass().getResourceAsStream("/maps/DizzyHighway.json")) {

      assertNotNull(stream, "DizzyHighway.json resource must exist");

      try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {

        JsonArray mapData = JsonParser.parseReader(reader).getAsJsonArray();

        BoardDefinition definition = new UniversityBoardLoader().load(mapData);

        assertEquals(13, definition.width());
        assertEquals(10, definition.height());

        Cell laserCell = definition.board().getCell(new Position(6, 4));
        assertNotNull(laserCell);

        Laser laser = null;

        for (BoardElement element : laserCell.getElements()) {
          if (element instanceof Laser foundLaser) {
            laser = foundLaser;
            break;
          }
        }

        assertNotNull(laser, "Expected laser at (6, 4)");
        assertEquals(Direction.NORTH, laser.getFiringDirection());
        assertEquals(1, laser.getBeamCount());

        Cell energyCell = definition.board().getCell(new Position(12, 0));
        assertNotNull(energyCell);

        EnergySpace energySpace = null;

        for (BoardElement element : energyCell.getElements()) {
          if (element instanceof EnergySpace foundEnergySpace) {
            energySpace = foundEnergySpace;
            break;
          }
        }

        assertNotNull(energySpace, "Expected energy space at (12, 0)");
        assertEquals(1, energySpace.getCount());
      }
    }
  }
}
