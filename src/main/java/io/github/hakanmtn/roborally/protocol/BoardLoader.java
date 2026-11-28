package io.github.hakanmtn.roborally.protocol;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.hakanmtn.roborally.model.Direction;
import io.github.hakanmtn.roborally.model.Position;
import io.github.hakanmtn.roborally.model.RotationDirection;
import io.github.hakanmtn.roborally.model.board.Board;
import io.github.hakanmtn.roborally.model.board.BoardDefinition;
import io.github.hakanmtn.roborally.model.board.Cell;
import io.github.hakanmtn.roborally.model.board.element.*;
import java.util.HashSet;
import java.util.Set;

public class BoardLoader {

  public BoardDefinition load(JsonArray gameMap) {
    if (gameMap.isEmpty()) {
      throw new IllegalArgumentException("Game map must not be empty");
    }
    Board board = new Board();

    int width = gameMap.size();
    int height = readArray(gameMap.get(0), "Map column 0").size();

    for (int x = 0; x < width; x++) {
      JsonArray column = readArray(gameMap.get(x), "Map column " + x);

      if (column.size() != height) {
        throw new IllegalArgumentException("All columns must have the same height");
      }

      for (int y = 0; y < height; y++) {
        JsonArray elements = readArray(column.get(y), "Cell at (" + x + ", " + y + ")");

        if (elements.isEmpty()) {
          throw new IllegalArgumentException("Cell elements must not be empty");
        }

        if (elements.size() == 1 && elements.get(0).isJsonNull()) {
          continue;
        }
        JsonObject firstElement = readObject(elements.get(0), "First cell element");
        String boardName = readString(firstElement.get("isOnBoard"), "Board name");

        Cell cell = new Cell(new Position(x, y), boardName);

        for (JsonElement elementValue : elements) {
          JsonObject element = readObject(elementValue, "Cell element");

          String elementBoardName = readString(element.get("isOnBoard"), "Board name");

          if (!boardName.equals(elementBoardName)) {
            throw new IllegalArgumentException(
                "All elements in a cell must have the same board name");
          }

          String type = readString(element.get("type"), "Element type");

          switch (type) {
            case "Empty" -> {}
            case "StartPoint" -> cell.addElement(new StartPoint());
            case "Wall" -> {
              JsonArray orientations = readArray(element.get("orientations"), "Wall orientations");

              Set<Direction> blockedEdges = new HashSet<>();

              for (JsonElement orientation : orientations) {
                Direction direction = parseDirection(readString(orientation, "Wall orientation"));
                blockedEdges.add(direction);
              }

              cell.addElement(new Wall(blockedEdges));
            }
            case "Laser" -> {
              Direction firingDirection = parseDirection(readSingleOrientation(element, "Laser"));

              int beamCount = readInteger(element.get("count"), "Laser count");

              cell.addElement(new Laser(firingDirection, beamCount));
            }
            case "Pit" -> cell.addElement(new Pit());
            case "CheckPoint" -> {
              int count = readInteger(element.get("count"), "Checkpoint count");
              cell.addElement(new Checkpoint(count));
            }
            case "EnergySpace" -> {
              int count = readInteger(element.get("count"), "EnergySpace count");
              cell.addElement(new EnergySpace(count));
            }
            case "RestartPoint" -> {
              JsonArray orientations =
                  readArray(element.get("orientations"), "RestartPoint orientations");
              Direction direction = parseDirection(readSingleOrientation(element, "RestartPoint"));

              cell.addElement(new RestartPoint(direction));
            }
            case "Antenna" -> {
              Direction direction = parseDirection(readSingleOrientation(element, "Antenna"));

              cell.addElement(new Antenna(direction));
            }
            case "Gear" -> {
              String rotation = readSingleOrientation(element, "Gear");

              RotationDirection direction =
                  switch (rotation) {
                    case "clockwise" -> RotationDirection.CLOCKWISE;
                    case "counterclockwise" -> RotationDirection.COUNTERCLOCKWISE;
                    default ->
                        throw new IllegalArgumentException(
                            "Unknown rotation direction: " + rotation);
                  };

              cell.addElement(new Gear(direction));
            }

            case "PushPanel" -> {
              Direction direction = parseDirection(readSingleOrientation(element, "PushPanel"));

              JsonArray registers = readArray(element.get("registers"), "PushPanel registers");
              Set<Integer> activeRegisters = new HashSet<>();
              for (int i = 0; i < registers.size(); i++) {
                activeRegisters.add(readInteger(registers.get(i), "PushPanel register"));
              }

              cell.addElement(new PushPanel(direction, activeRegisters));
            }

            case "ConveyorBelt" -> {
              JsonArray orientations =
                  readArray(element.get("orientations"), "ConveyorBelt orientations");

              if (orientations.size() < 2) {
                throw new IllegalArgumentException(
                    "ConveyorBelt must have at least two orientations");
              }

              Direction exitDirection =
                  parseDirection(readString(orientations.get(0), "ConveyorBelt exit direction"));
              Set<Direction> entryDirections = new HashSet<>();

              for (int i = 1; i < orientations.size(); i++) {
                entryDirections.add(
                    parseDirection(
                        readString(orientations.get(i), "ConveyorBelt entry direction")));
              }

              int speed = readInteger(element.get("speed"), "ConveyorBelt speed");

              cell.addElement(new ConveyorBelt(speed, exitDirection, entryDirections));
            }

            default -> throw new IllegalArgumentException("Unsupported board element: " + type);
          }
        }
        board.addCell(cell);
      }
    }

    return new BoardDefinition(board, width, height);
  }

  private Direction parseDirection(String direction) {
    return switch (direction) {
      case "top" -> Direction.NORTH;
      case "right" -> Direction.EAST;
      case "bottom" -> Direction.SOUTH;
      case "left" -> Direction.WEST;
      default -> throw new IllegalArgumentException("Unknown direction: " + direction);
    };
  }

  private int readInteger(JsonElement value, String fieldName) {
    if (value == null || value.isJsonNull()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }

    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException(fieldName + " must be a JSON number");
    }

    try {
      return value.getAsBigDecimal().intValueExact();
    } catch (ArithmeticException | NumberFormatException e) {
      throw new IllegalArgumentException(fieldName + " must be an integer within the int range", e);
    }
  }

  private JsonArray readArray(JsonElement value, String fieldName) {
    if (value == null || value.isJsonNull()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }

    if (!value.isJsonArray()) {
      throw new IllegalArgumentException(fieldName + " must be a JSON array");
    }

    return value.getAsJsonArray();
  }

  private String readSingleOrientation(JsonObject element, String elementType) {
    JsonArray orientations = readArray(element.get("orientations"), elementType + "orientations");

    if (orientations.size() != 1) {
      throw new IllegalArgumentException(elementType + " must have exactly one orientation");
    }

    return readString(orientations.get(0), elementType + " orientation");
  }

  private String readString(JsonElement value, String fieldName) {
    if (value == null || value.isJsonNull()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new IllegalArgumentException(fieldName + " must be a JSON string");
    }

    return value.getAsString();
  }

  private JsonObject readObject(JsonElement value, String fieldName) {
    if (value == null || value.isJsonNull()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }
    if (!value.isJsonObject()) {
      throw new IllegalArgumentException(fieldName + " must be a JSON object");
    }

    return value.getAsJsonObject();
  }
}
