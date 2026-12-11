package io.github.hakanmtn.roborally.server;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import io.github.hakanmtn.roborally.model.board.BoardDefinition;
import io.github.hakanmtn.roborally.model.board.Cell;
import io.github.hakanmtn.roborally.protocol.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChatServerTest {

  @Test
  void assignedClientIdsArePositiveAndDistinct() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    int secondId = chatServer.assignClientId();

    assertTrue(firstId > 0);
    assertTrue(secondId > 0);
    assertNotEquals(firstId, secondId);
  }

  @Test
  void playersWithTheSameNameCanChooseDifferentFigures() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    int secondId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5)));
    assertTrue(chatServer.trySelectFigure(secondId, new PlayerValuesBody("Alex", 2)));
  }

  @Test
  void rejectsFigureAlreadySelectedByAnotherPlayer() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    int secondId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5)));
    assertFalse(chatServer.trySelectFigure(secondId, new PlayerValuesBody("Sam", 5)));
  }

  @Test
  void playerCanChooseAnotherFigureAfterRejection() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    int secondId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5)));
    assertFalse(chatServer.trySelectFigure(secondId, new PlayerValuesBody("Sam", 5)));
    assertTrue(chatServer.trySelectFigure(secondId, new PlayerValuesBody("Sam", 2)));
  }

  @Test
  void rejectedSelectionKeepsFigureUnavailableToOtherPlayers() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    int secondId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5)));
    assertFalse(chatServer.trySelectFigure(secondId, new PlayerValuesBody("Sam", 5)));

    int thirdId = chatServer.assignClientId();
    assertFalse(chatServer.trySelectFigure(thirdId, new PlayerValuesBody("Kim", 5)));
  }

  @Test
  void selectedPlayersIncludePreviouslyAcceptedPlayer() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5));

    assertEquals(List.of(new PlayerAddedBody(alexId, "Alex", 5)), chatServer.getSelectedPlayers());
  }

  @Test
  void removingPlayerSelectionFreesFigureForAnotherPlayer() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    int secondId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5)));
    assertFalse(chatServer.trySelectFigure(secondId, new PlayerValuesBody("Sam", 5)));

    chatServer.removePlayerSelection(firstId);
    assertTrue(chatServer.trySelectFigure(secondId, new PlayerValuesBody("Sam", 5)));
  }

  @Test
  void rejectsReadyStatusBeforeFigureSelection() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();

    assertFalse(chatServer.trySetReady(firstId, true));
  }

  @Test
  void selectedPlayerCanBecomeReady() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5)));

    assertTrue(chatServer.trySetReady(firstId, true));
    assertTrue(chatServer.isPlayerReady(firstId));
  }

  @Test
  void readyPlayerCanBecomeNotReady() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5));

    assertTrue(chatServer.trySetReady(firstId, true));
    assertTrue(chatServer.isPlayerReady(firstId));

    assertTrue(chatServer.trySetReady(firstId, false));
    assertFalse(chatServer.isPlayerReady(firstId));
  }

  @Test
  void playerStatusesIncludeCurrentReadyState() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5));

    assertTrue(chatServer.trySetReady(firstId, true));
    assertTrue(chatServer.isPlayerReady(firstId));

    assertEquals(List.of(new PlayerStatusBody(firstId, true)), chatServer.getPlayerStatuses());
  }

  @Test
  void selectedPlayerWithoutStatusIsReportedAsNotReady() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    assertTrue(chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5)));

    assertEquals(List.of(new PlayerStatusBody(firstId, false)), chatServer.getPlayerStatuses());
  }

  @Test
  void removingPlayerSelectionClearsReadyState() {
    ChatServer chatServer = new ChatServer();
    int firstId = chatServer.assignClientId();
    chatServer.trySelectFigure(firstId, new PlayerValuesBody("Alex", 5));
    assertTrue(chatServer.trySetReady(firstId, true));
    assertTrue(chatServer.isPlayerReady(firstId));
    chatServer.removePlayerSelection(firstId);

    assertFalse(chatServer.isPlayerReady(firstId));
    assertTrue(chatServer.getPlayerStatuses().isEmpty());
  }

  @Test
  void firstReadyPlayerGetsMapSelectionTurn() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    int samId = chatServer.assignClientId();

    chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5));
    chatServer.trySelectFigure(samId, new PlayerValuesBody("Sam", 2));

    assertTrue(chatServer.trySetReady(samId, true));
    assertTrue(chatServer.trySetReady(alexId, true));
    assertEquals(samId, chatServer.getMapSelectorId());
  }

  @Test
  void playerRejoiningReadyOrderGoesToTheEnd() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    int samId = chatServer.assignClientId();

    chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5));
    chatServer.trySelectFigure(samId, new PlayerValuesBody("Sam", 2));

    assertTrue(chatServer.trySetReady(samId, true));
    assertTrue(chatServer.trySetReady(alexId, true));

    assertEquals(samId, chatServer.getMapSelectorId());

    assertTrue(chatServer.trySetReady(samId, false));
    assertEquals(alexId, chatServer.getMapSelectorId());

    assertTrue(chatServer.trySetReady(samId, true));
    assertEquals(alexId, chatServer.getMapSelectorId());
  }

  @Test
  void disconnectingMapSelectorPassesTurnToNextReadyPlayer() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    int samId = chatServer.assignClientId();

    chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5));
    chatServer.trySelectFigure(samId, new PlayerValuesBody("Sam", 2));

    assertTrue(chatServer.trySetReady(samId, true));
    assertTrue(chatServer.trySetReady(alexId, true));
    assertEquals(samId, chatServer.getMapSelectorId());

    chatServer.removePlayerSelection(samId);

    assertEquals(alexId, chatServer.getMapSelectorId());
  }

  @Test
  void removingLastReadyPlayerLeavesNoMapSelector() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5));

    assertTrue(chatServer.trySetReady(alexId, true));
    assertEquals(alexId, chatServer.getMapSelectorId());

    chatServer.removePlayerSelection(alexId);

    assertNull(chatServer.getMapSelectorId());
  }

  @Test
  void repeatingReadyStatusPreservesMapSelectionTurn() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    int samId = chatServer.assignClientId();

    chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5));
    chatServer.trySelectFigure(samId, new PlayerValuesBody("Sam", 2));

    assertTrue(chatServer.trySetReady(alexId, true));
    assertTrue(chatServer.trySetReady(samId, true));
    assertEquals(alexId, chatServer.getMapSelectorId());

    assertTrue(chatServer.trySetReady(alexId, true));
    assertEquals(alexId, chatServer.getMapSelectorId());
  }

  @Test
  void rejectsMapSelectionFromPlayerWithoutSelectionTurn() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    int samId = chatServer.assignClientId();

    chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5));
    chatServer.trySelectFigure(samId, new PlayerValuesBody("Sam", 2));

    assertTrue(chatServer.trySetReady(alexId, true));
    assertTrue(chatServer.trySetReady(samId, true));

    assertEquals(alexId, chatServer.getMapSelectorId());

    assertFalse(chatServer.trySelectMap(samId, "Dizzy Highway"));
  }

  @Test
  void mapSelectorCanChooseAvailableMap() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5));

    assertTrue(chatServer.trySetReady(alexId, true));
    assertEquals(alexId, chatServer.getMapSelectorId());

    assertTrue(chatServer.trySelectMap(alexId, "Dizzy Highway"));
    assertEquals("Dizzy Highway", chatServer.getSelectedMap());
  }

  @Test
  void rejectsUnavailableMapWithoutChangingSelectedMap() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5));

    assertTrue(chatServer.trySetReady(alexId, true));
    assertEquals(alexId, chatServer.getMapSelectorId());

    assertTrue(chatServer.trySelectMap(alexId, "Dizzy Highway"));
    assertFalse(chatServer.trySelectMap(alexId, "Unknown Map"));

    assertEquals("Dizzy Highway", chatServer.getSelectedMap());
  }

  @Test
  void sendingToUnknownClientReturnsFalse() {
    ChatServer chatServer = new ChatServer();

    assertFalse(chatServer.sendToClient(42, "Hello"));
  }

  @Test
  void gameCannotStartWithoutPlayers() {
    ChatServer server = new ChatServer();

    assertFalse(server.canStartGame());
  }

  @Test
  void gameCanStartWhenTwoPlayersAreReadyAndMapIsSelected() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    int samId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5)));
    assertTrue(chatServer.trySelectFigure(samId, new PlayerValuesBody("Sam", 2)));

    assertTrue(chatServer.trySetReady(alexId, true));
    assertTrue(chatServer.trySetReady(samId, true));
    assertTrue(chatServer.trySelectMap(alexId, "Dizzy Highway"));

    assertTrue(chatServer.canStartGame());
  }

  @Test
  void gameCannotStartWhenOneOfFivePlayersIsNotReady() {
    ChatServer server = new ChatServer();

    int firstId = server.assignClientId();
    assertTrue(server.trySelectFigure(firstId, new PlayerValuesBody("Alex", 1)));
    assertTrue(server.trySetReady(firstId, true));
    assertTrue(server.trySelectMap(firstId, "Dizzy Highway"));

    for (int figure = 2; figure <= 5; figure++) {
      int clientId = server.assignClientId();
      assertTrue(server.trySelectFigure(clientId, new PlayerValuesBody("Player" + figure, figure)));

      if (figure < 5) {
        assertTrue(server.trySetReady(clientId, true));
      }
    }

    assertFalse(server.canStartGame());
  }

  @Test
  void gameCannotStartWithOnlyOneReadyPlayer() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 1)));
    assertTrue(chatServer.trySetReady(alexId, true));
    assertTrue(chatServer.trySelectMap(alexId, "Dizzy Highway"));

    assertFalse(chatServer.canStartGame());
  }

  @Test
  void gameCannotStartBeforeMapIsSelected() {
    ChatServer chatServer = new ChatServer();
    int alexId = chatServer.assignClientId();
    int samId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5)));
    assertTrue(chatServer.trySelectFigure(samId, new PlayerValuesBody("Sam", 2)));
    assertTrue(chatServer.trySetReady(alexId, true));
    assertTrue(chatServer.trySetReady(samId, true));

    assertFalse(chatServer.canStartGame());
  }

  @Test
  void gameCannotStartTwice() {
    ChatServer server = new ChatServer();
    int alexId = server.assignClientId();
    int samId = server.assignClientId();

    assertTrue(server.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5)));
    assertTrue(server.trySelectFigure(samId, new PlayerValuesBody("Sam", 2)));

    assertTrue(server.trySetReady(alexId, true));
    assertTrue(server.trySetReady(samId, true));
    assertTrue(server.trySelectMap(alexId, "Dizzy Highway"));

    assertTrue(server.tryStartGame());
    assertFalse(server.tryStartGame());
  }

  @Test
  void gameCanStartAfterAnEarlierRejectedAttempt() {
    ChatServer chatServer = new ChatServer();

    assertFalse(chatServer.tryStartGame());

    int alexId = chatServer.assignClientId();
    int samId = chatServer.assignClientId();

    assertTrue(chatServer.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5)));
    assertTrue(chatServer.trySelectFigure(samId, new PlayerValuesBody("Sam", 2)));

    assertTrue(chatServer.trySetReady(alexId, true));
    assertTrue(chatServer.trySetReady(samId, true));
    assertTrue(chatServer.trySelectMap(alexId, "Dizzy Highway"));

    assertTrue(chatServer.tryStartGame());
  }

  @Test
  void startingGameLoadsSelectedBoard() {
    ChatServer server = new ChatServer();

    int alexId = server.assignClientId();
    int samId = server.assignClientId();

    assertTrue(server.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5)));
    assertTrue(server.trySelectFigure(samId, new PlayerValuesBody("Sam", 2)));

    assertTrue(server.trySetReady(alexId, true));
    assertTrue(server.trySetReady(samId, true));
    assertTrue(server.trySelectMap(alexId, "Dizzy Highway"));

    assertTrue(server.tryStartGame());

    BoardDefinition definition = server.getBoardDefinition();

    assertNotNull(definition);

    assertEquals(13, definition.width());
    assertEquals(10, definition.height());
  }

  private static class RecordingChatServer extends ChatServer {
    private final List<String> messages = new ArrayList<>();

    @Override
    void broadcast(String message) {
      messages.add(message);
    }
  }

  @Test
  void startingGameBroadcastsGameStartedOnlyOnce() {
    RecordingChatServer server = new RecordingChatServer();

    int alexId = server.assignClientId();
    int samId = server.assignClientId();

    assertTrue(server.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5)));
    assertTrue(server.trySelectFigure(samId, new PlayerValuesBody("Sam", 2)));

    assertTrue(server.trySetReady(alexId, true));
    assertTrue(server.trySetReady(samId, true));
    assertTrue(server.trySelectMap(alexId, "Dizzy Highway"));

    server.startGameIfReady();
    server.startGameIfReady();

    assertEquals(1, server.messages.size());

    JsonMessageCodec codec = new JsonMessageCodec();
    ProtocolMessage<JsonObject> message =
        (ProtocolMessage<JsonObject>) codec.decode(server.messages.get(0));

    assertEquals("GameStarted", message.messageType());

    GameStartedBody body = codec.decodeBody(message.messageBody(), GameStartedBody.class);

    assertEquals(13, body.gameMap().size());
    assertEquals(10, body.gameMap().get(0).getAsJsonArray().size());
  }

  @Test
  void rejectsMapSelectionAfterGameStarted() {
    ChatServer server = new ChatServer();

    int alexId = server.assignClientId();
    int samId = server.assignClientId();

    assertTrue(server.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5)));
    assertTrue(server.trySelectFigure(samId, new PlayerValuesBody("Sam", 2)));

    assertTrue(server.trySetReady(alexId, true));
    assertTrue(server.trySetReady(samId, true));
    assertTrue(server.trySelectMap(alexId, "Dizzy Highway"));
    assertTrue(server.tryStartGame());

    assertFalse(server.trySelectMap(alexId, "Dizzy Highway" ));
  }

  @Test
  void rejectsFigureSeleectionAfterGameStarted() {
    ChatServer server = new ChatServer();

    int alexId = server.assignClientId();
    int samId = server.assignClientId();

    assertTrue(server.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5)));
    assertTrue(server.trySelectFigure(samId, new PlayerValuesBody("Sam", 2)));

    assertTrue(server.trySetReady(alexId, true));
    assertTrue(server.trySetReady(samId, true));
    assertTrue(server.trySelectMap(alexId, "Dizzy Highway"));
    assertTrue(server.tryStartGame());

    assertFalse(server.trySelectFigure(alexId, new PlayerValuesBody("Alex", 3)));
  }

  @Test
  void rejectsReadyStatusAfterGameStarted() {
    ChatServer server = new ChatServer();

    int alexId = server.assignClientId();
    int samId = server.assignClientId();

    assertTrue(server.trySelectFigure(alexId, new PlayerValuesBody("Alex", 5)));
    assertTrue(server.trySelectFigure(samId, new PlayerValuesBody("Sam", 2)));

    assertTrue(server.trySetReady(alexId, true));
    assertTrue(server.trySetReady(samId, true));
    assertTrue(server.trySelectMap(alexId, "Dizzy Highway"));
    assertTrue(server.tryStartGame());

    assertFalse(server.trySetReady(alexId, false));

    assertTrue(server.isPlayerReady(alexId));
    assertEquals(alexId, server.getMapSelectorId());
  }
}
