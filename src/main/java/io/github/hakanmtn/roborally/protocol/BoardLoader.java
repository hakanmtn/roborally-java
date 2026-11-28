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
    Board board = new Board();

    int width = gameMap.size();
    int height = gameMap.get(0).getAsJsonArray().size();

    for (int x = 0; x < width; x++) {
      JsonArray column = gameMap.get(x).getAsJsonArray();

      for (int y = 0; y < height; y++) {
        JsonArray elements = column.get(y).getAsJsonArray();

        if (elements.size() == 1 && elements.get(0).isJsonNull()) {
          continue;
        }
        JsonObject firstElement = elements.get(0).getAsJsonObject();
        String boardName = firstElement.get("isOnBoard").getAsString();

        Cell cell = new Cell(new Position(x, y), boardName);

        for (JsonElement elementValue : elements) {
          JsonObject element = elementValue.getAsJsonObject();
          String type = element.get("type").getAsString();

          switch (type) {
            case "Empty" -> {}
            case "StartPoint" -> cell.addElement(new StartPoint());
            case "Wall" -> {
              JsonArray orientations = element.getAsJsonArray("orientations");
              Set<Direction> blockedEdges = new HashSet<>();

              for (JsonElement orientation : orientations) {
                Direction direction = parseDirection(orientation.getAsString());
                blockedEdges.add(direction);
              }

              cell.addElement(new Wall(blockedEdges));
            }
            case "Laser" -> {
              JsonArray orientations = element.getAsJsonArray("orientations");
              Direction firingDirection = parseDirection(orientations.get(0).getAsString());

              int beamCount = element.get("count").getAsInt();

              cell.addElement(new Laser(firingDirection, beamCount));
            }
            case "Pit" -> cell.addElement(new Pit());
            case "CheckPoint" -> {
              int count = element.get("count").getAsInt();
              cell.addElement(new Checkpoint(count));
            }
            case "EnergySpace" -> {
              int count = element.get("count").getAsInt();
              cell.addElement(new EnergySpace(count));
            }
            case "RestartPoint" -> {
              JsonArray orientations = element.getAsJsonArray("orientations");
              Direction direction = parseDirection(orientations.get(0).getAsString());

              cell.addElement(new RestartPoint(direction));
            }
            case "Antenna" -> {
              JsonArray orientations = element.getAsJsonArray("orientations");
              Direction direction = parseDirection(orientations.get(0).getAsString());

              cell.addElement(new Antenna(direction));
            }
            case "Gear" -> {
              JsonArray orientations = element.getAsJsonArray("orientations");
              String rotation = orientations.get(0).getAsString();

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
              JsonArray orientations = element.getAsJsonArray("orientations");
              Direction direction = parseDirection(orientations.get(0).getAsString());

              JsonArray registers = element.getAsJsonArray("registers");
              Set<Integer> activeRegisters = new HashSet<>();
              for (int i = 0; i < registers.size(); i++) {
                activeRegisters.add(registers.get(i).getAsInt());
              }

              cell.addElement(new PushPanel(direction, activeRegisters));
            }

            case "ConveyorBelt" -> {
              JsonArray orientations = element.getAsJsonArray("orientations");
              Direction exitDirection = parseDirection(orientations.get(0).getAsString());

              Set<Direction> entryDirections = new HashSet<>();
              for (int i = 1; i < orientations.size(); i++) {
                entryDirections.add(parseDirection(orientations.get(i).getAsString()));
              }

              int speed = element.get("speed").getAsInt();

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
}
