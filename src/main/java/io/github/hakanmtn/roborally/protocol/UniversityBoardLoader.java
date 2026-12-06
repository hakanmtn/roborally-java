package io.github.hakanmtn.roborally.protocol;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import io.github.hakanmtn.roborally.model.board.BoardDefinition;

public class UniversityBoardLoader {

  public BoardDefinition load(JsonArray mapData) {
    int width = 0;
    int height = 0;

    for (JsonElement value : mapData) {
      JsonObject element = value.getAsJsonObject();

      int x = readCoordinate(element.get("x"), "x");
      int y = readCoordinate(element.get("y"), "y");

      width = Math.max(width, x + 1);
      height = Math.max(height, y + 1);
    }

    JsonArray gameMap = new JsonArray();

    for (int x = 0; x < width; x++) {
      JsonArray column = new JsonArray();

      for (int y = 0; y < height; y++) {
        JsonArray missingCell = new JsonArray();
        missingCell.add(JsonNull.INSTANCE);
        column.add(missingCell);
      }

      gameMap.add(column);
    }

    for (JsonElement value : mapData) {
      JsonObject source = value.getAsJsonObject();

      int x = readCoordinate(source.get("x"), "x");
      int y = readCoordinate(source.get("y"), "y");

      JsonArray column = gameMap.get(x).getAsJsonArray();
      JsonArray elements = column.get(y).getAsJsonArray();

      if (elements.size() == 1 && elements.get(0).isJsonNull()) {
        elements = new JsonArray();
        column.set(y, elements);
      }

      JsonObject element = source.deepCopy();
      element.remove("x");
      element.remove("y");

      String type = element.get("type").getAsString();

      if ("Laser".equals(type)) {
        int count = findLaserCount(source, mapData);
        element.addProperty("count", count);
      } else if ("LaserLine".equals(type)) {
        validateLaserLineSource(source, mapData);

        element = new JsonObject();
        element.addProperty("type", "Empty");
        element.addProperty("isOnBoard", source.get("isOnBoard").getAsString());
      } else if ("EnergySpace".equals(type) && !element.has("count")) {
        element.addProperty("count", 1);
      }

      elements.add(element);
    }

    return new BoardLoader().load(gameMap);
  }

  private int readCoordinate(JsonElement value, String fieldName) {
    if (value == null || value.isJsonNull()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }

    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException(fieldName + " must be a JSON number");
    }

    int coordinate;

    try {
      coordinate = value.getAsBigDecimal().intValueExact();

    } catch (ArithmeticException | NumberFormatException e) {
      throw new IllegalArgumentException(fieldName + " must be an integer within the int range", e);
    }

    if (coordinate < 0) {
      throw new IllegalArgumentException(fieldName + " must be a non-negative integer");
    }

    return coordinate;
  }

  private int findLaserCount(JsonObject laser, JsonArray mapData) {
    int x = readCoordinate(laser.get("x"), "x");
    int y = readCoordinate(laser.get("y"), "y");

    String direction = readSingleOrientation(laser, "Laser");

    int beamX = x;
    int beamY = y;
    String expectedOrientation;

    switch (direction) {
      case "top" -> {
        beamY--;
        expectedOrientation = "bottom";
      }
      case "right" -> {
        beamX++;
        expectedOrientation = "left";
      }
      case "bottom" -> {
        beamY++;
        expectedOrientation = "top";
      }
      case "left" -> {
        beamX--;
        expectedOrientation = "right";
      }
      default -> throw new IllegalArgumentException("Unknown laser direction: " + direction);
    }

    Integer matchedCount = null;
    for (JsonElement value : mapData) {
      JsonObject candidate = value.getAsJsonObject();

      if (!"LaserLine".equals(candidate.get("type").getAsString())) {
        continue;
      }

      int candidateX = readCoordinate(candidate.get("x"), "x");
      int candidateY = readCoordinate(candidate.get("y"), "y");

      if (candidateX != beamX || candidateY != beamY) {
        continue;
      }

      String orientation = readSingleOrientation(candidate, "LaserLine");

      if (!expectedOrientation.equals(orientation)) {
        continue;
      }

      if (!laser.get("isOnBoard").getAsString().equals(candidate.get("isOnBoard").getAsString())) {
        continue;
      }
      if (matchedCount != null) {
        throw new IllegalArgumentException(
            "Multiple matching LaserLines for laser at (" + x + ", " + y + ")");
      }

      JsonElement count = candidate.get("count");
      if (count == null || count.isJsonNull()) {
        throw new IllegalArgumentException("LaserLine count is required");
      }
      if (!count.isJsonPrimitive() || !count.getAsJsonPrimitive().isNumber()) {
        throw new IllegalArgumentException("LaserLine count must be a JSON number");
      }

      try {
        matchedCount = count.getAsBigDecimal().intValueExact();
      } catch (ArithmeticException | NumberFormatException e) {
        throw new IllegalArgumentException(
            "LaserLine count must be an integer within the int range", e);
      }
    }

    if (matchedCount == null) {
      throw new IllegalArgumentException(
          "No matching LaserLine for laser at (" + x + ", " + y + ")");
    }
    return matchedCount;
  }

  private String readSingleOrientation(JsonObject element, String elementType) {
    JsonElement value = element.get("orientations");

    if (value == null || value.isJsonNull()) {
      throw new IllegalArgumentException(elementType + " orientations are required");
    }

    if (!value.isJsonArray()) {
      throw new IllegalArgumentException(elementType + " orientations must be a JSON array");
    }

    JsonArray orientations = value.getAsJsonArray();

    if (orientations.size() != 1) {
      throw new IllegalArgumentException(elementType + " must have exactly one orientation");
    }

    JsonElement orientation = orientations.get(0);

    if (!orientation.isJsonPrimitive() || !orientation.getAsJsonPrimitive().isString()) {
      throw new IllegalArgumentException(elementType + " orientations must be a JSON string");
    }

    return orientation.getAsString();
  }

  private void validateLaserLineSource(JsonObject laserLine, JsonArray mapData) {

    int x = readCoordinate(laserLine.get("x"), "x");
    int y = readCoordinate(laserLine.get("y"), "y");

    String orientation = readSingleOrientation(laserLine, "LaserLine");

    int sourceX = x;
    int sourceY = y;
    String expectedDirection;

    switch (orientation) {
      case "top" -> {
        sourceY--;
        expectedDirection = "bottom";
      }
      case "right" -> {
        sourceX++;
        expectedDirection = "left";
      }
      case "bottom" -> {
        sourceY++;
        expectedDirection = "top";
      }
      case "left" -> {
        sourceX--;
        expectedDirection = "right";
      }
      default ->
          throw new IllegalArgumentException("Unknown LaserLine orientation: " + orientation);
    }

    int matches = 0;

    for (JsonElement value : mapData) {
      JsonObject candidate = value.getAsJsonObject();

      if (!"Laser".equals(candidate.get("type").getAsString())) {
        continue;
      }

      int candidateX = readCoordinate(candidate.get("x"), "x");
      int candidateY = readCoordinate(candidate.get("y"), "y");

      if (candidateX != sourceX || candidateY != sourceY) {
        continue;
      }

      if (!expectedDirection.equals(readSingleOrientation(candidate, "Laser"))) {
        continue;
      }

      if (!laserLine
          .get("isOnBoard")
          .getAsString()
          .equals(candidate.get("isOnBoard").getAsString())) {
        continue;
      }

      matches++;
    }

    if (matches != 1) {
      throw new IllegalArgumentException(
          "LaserLine at (" + x + ", " + y + ") must have exactly one matching Laser source");
    }
  }
}
