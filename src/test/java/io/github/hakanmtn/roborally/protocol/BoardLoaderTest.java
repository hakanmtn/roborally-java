package io.github.hakanmtn.roborally.protocol;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import io.github.hakanmtn.roborally.model.Direction;
import io.github.hakanmtn.roborally.model.Position;
import io.github.hakanmtn.roborally.model.RotationDirection;
import io.github.hakanmtn.roborally.model.board.BoardDefinition;
import io.github.hakanmtn.roborally.model.board.Cell;
import io.github.hakanmtn.roborally.model.board.element.*;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BoardLoaderTest {
  @Test
  void loadsSingleEmptyCell() {

    JsonArray gameMap =
        JsonParser.parseString(
                """
            [
              [
                [
                  {"type": "Empty", "isOnBoard": "4A"}
                ]
              ]
            ]
            """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);

    assertEquals(1, definition.width());
    assertEquals(1, definition.height());

    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals("4A", cell.getBoardName());
    assertTrue(cell.getElements().isEmpty());
  }

  @Test
  void skipsMissingCellWithoutShiftingCoordinates() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [null],
            [{"type": "Empty", "isOnBoard": "4A"}]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);

    assertEquals(1, definition.width());
    assertEquals(2, definition.height());

    assertNull(definition.board().getCell(new Position(0, 0)));

    Cell cell = definition.board().getCell(new Position(0, 1));

    assertNotNull(cell);
    assertEquals("4A", cell.getBoardName());
    assertTrue(cell.getElements().isEmpty());
  }

  @Test
  void loadsStartPointIntoCell() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {"type": "StartPoint", "isOnBoard": "4A"}
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals("4A", cell.getBoardName());
    assertEquals(1, cell.getElements().size());
    assertInstanceOf(StartPoint.class, cell.getElements().getFirst());
  }

  @Test
  void loadsWallWithBlockedEdge() {

    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {
                "type": "Wall",
                "isOnBoard": "4A",
                "orientations": ["top"]
              }
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    Wall wall = assertInstanceOf(Wall.class, cell.getElements().getFirst());

    assertEquals(Set.of(Direction.NORTH), wall.getBlockedEdges());
  }

  @Test
  void loadsMultipleElementsInfoSameCell() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {"type": "StartPoint", "isOnBoard": "4A"},
              {
                "type": "Wall",
                "isOnBoard": "4A",
                "orientations": ["top"]
              }
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(2, cell.getElements().size());

    assertInstanceOf(StartPoint.class, cell.getElements().getFirst());

    Wall wall = assertInstanceOf(Wall.class, cell.getElements().get(1));
    assertEquals(Set.of(Direction.NORTH), wall.getBlockedEdges());
  }

  @Test
  void loadsLaserWithDirectionAndBeamCount() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {
                "type": "Laser",
                "isOnBoard": "4A",
                "orientations": ["right"],
                "count": 2
              }
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    Laser laser = assertInstanceOf(Laser.class, cell.getElements().getFirst());

    assertEquals(Direction.EAST, laser.getFiringDirection());
    assertEquals(2, laser.getBeamCount());
  }

  @Test
  void loadsPitIntoCell() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {"type": "Pit", "isOnBoard": "4A"}
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());
    assertInstanceOf(Pit.class, cell.getElements().getFirst());
  }

  @Test
  void loadsCheckpointWithNumber() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {"type": "CheckPoint", "isOnBoard": "4A", "count": 2}
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    Checkpoint checkpoint = assertInstanceOf(Checkpoint.class, cell.getElements().getFirst());
    assertEquals(2, checkpoint.getNumber());
  }

  @Test
  void loadsEnergySpaceWithCount() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {"type": "EnergySpace", "isOnBoard": "4A", "count": 3}
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    EnergySpace energy = assertInstanceOf(EnergySpace.class, cell.getElements().getFirst());
    assertEquals(3, energy.getCount());
  }

  @Test
  void loadsRestartPointWithDirection() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {
                "type": "RestartPoint",
                "isOnBoard": "4A",
                "orientations": ["bottom"]
              }
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    RestartPoint restartPoint = assertInstanceOf(RestartPoint.class, cell.getElements().getFirst());
    assertEquals(Direction.SOUTH, restartPoint.getDirection());
  }

  @Test
  void loadsAntennaWithFacingDirection() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {
                "type": "Antenna",
                "isOnBoard": "4A",
                "orientations": ["left"]
              }
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    Antenna antenna = assertInstanceOf(Antenna.class, cell.getElements().getFirst());
    assertEquals(Direction.WEST, antenna.getFacing());
  }

  @Test
  void loadsCounterclockwiseGear() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {
                "type": "Gear",
                "isOnBoard": "4A",
                "orientations": ["counterclockwise"]
              }
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    Gear gear = assertInstanceOf(Gear.class, cell.getElements().getFirst());

    assertEquals(RotationDirection.COUNTERCLOCKWISE, gear.getRotationDirection());
  }

  @Test
  void loadsClockwiseGear() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {
                "type": "Gear",
                "isOnBoard": "4A",
                "orientations": ["clockwise"]
              }
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    Gear gear = assertInstanceOf(Gear.class, cell.getElements().get(0));

    assertEquals(RotationDirection.CLOCKWISE, gear.getRotationDirection());
  }

  @Test
  void loadsPushPanelWithDirectionAndActiveRegisters() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {
                "type": "PushPanel",
                "isOnBoard": "4A",
                "orientations": ["right"],
                "registers": [1, 3, 5]
              }
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());
    PushPanel pushPanel = assertInstanceOf(PushPanel.class, cell.getElements().getFirst());

    assertEquals(Direction.EAST, pushPanel.getDirection());
    assertEquals(3, pushPanel.getActiveRegisters().size());
  }

  @Test
  void loadsConveyorBeltWithSpeedExitAndEntryDirections() {
    JsonArray gameMap =
        JsonParser.parseString(
                """
        [
          [
            [
              {
                "type": "ConveyorBelt",
                "isOnBoard": "4A",
                "speed": 2,
                "orientations": ["right", "left", "top"]
              }
            ]
          ]
        ]
        """)
            .getAsJsonArray();

    BoardDefinition definition = new BoardLoader().load(gameMap);
    Cell cell = definition.board().getCell(new Position(0, 0));

    assertNotNull(cell);
    assertEquals(1, cell.getElements().size());

    ConveyorBelt belt = assertInstanceOf(ConveyorBelt.class, cell.getElements().get(0));
    assertEquals(2, belt.getSpeed());

    assertEquals(Direction.EAST, belt.getExitDirection());
    assertEquals(Set.of(Direction.WEST, Direction.NORTH), belt.getEntryDirections());
  }
}
