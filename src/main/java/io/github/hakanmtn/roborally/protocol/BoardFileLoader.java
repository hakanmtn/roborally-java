package io.github.hakanmtn.roborally.protocol;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import io.github.hakanmtn.roborally.model.board.BoardDefinition;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class BoardFileLoader {

  public BoardDefinition load(String resourcePath) throws IOException {
    JsonArray gameMap = readJsonArray(resourcePath);
    return new BoardLoader().load(gameMap);
  }

  public BoardDefinition loadUniversityMap(String resourcePath) throws IOException {
    JsonArray mapData = readJsonArray(resourcePath);
    return new UniversityBoardLoader().load(mapData);
  }

  private JsonArray readJsonArray(String resourcePath) throws IOException {
    InputStream stream = BoardFileLoader.class.getResourceAsStream(resourcePath);
    if (stream == null) {
      throw new IllegalArgumentException("Board resource not found: " + resourcePath);
    }

    try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
      JsonElement root = JsonParser.parseReader(reader);

      if (!root.isJsonArray()) {
        throw new IllegalArgumentException(
            "Board resource must contain a JSON array: " + resourcePath);
      }

      return root.getAsJsonArray();
    } catch (JsonSyntaxException e) {
      throw new IllegalArgumentException("Invalid JSON in resource: " + resourcePath, e);
    }
  }
}
