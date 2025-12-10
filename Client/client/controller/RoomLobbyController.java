package client.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.Arrays;
import java.util.HashMap;
import java.util.function.Consumer;

import client.model.Player;
import client.model.Room;
import client.playerSocket.BusEvent;
import client.playerSocket.PlayerSocket;

public class RoomLobbyController {

    private Room room = null;
    private boolean amIRoomMaster = true;
    private Consumer<String> joinRoomHandler;
    private Consumer<String> leaveRoomHandler;
    private Consumer<String> startRoomHandler;

    @FXML
    private Label roomNameLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private VBox playerContainer; // Wadah list pemain
    @FXML
    private Button startButton;

    public void initData(Room room) {
        this.room = room;
        System.out.println(room.toString());
        this.amIRoomMaster = room.getHost().getId() == PlayerSocket.getCurrentPlayer().getId();

        roomNameLabel.setText(room.getName());

        if (amIRoomMaster) {
            if (room.getPlayers().size() > 1) {
                statusLabel.setText("YOU ARE THE ROOM MASTER. READY TO START!");
                startButton.setDisable(false); // Aktifkan tombol start
                // Style Tombol Aktif (Hijau)
                startButton.setStyle(
                        "-fx-background-color: #00ff41; -fx-text-fill: #000000; -fx-font-weight: bold; -fx-font-family: 'Consolas'; -fx-cursor: hand; -fx-font-size: 14; -fx-padding: 10 20;");
            } else {
                statusLabel.setText("YOU ARE THE ROOM MASTER. WAITING FOR PLAYERS...");
                startButton.setDisable(true); // Matikan tombol start
                // Style Tombol Mati (Abu-abu transparan)
                startButton.setStyle(
                        "-fx-background-color: transparent; -fx-text-fill: #888888; -fx-border-color: #888888; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-padding: 10 20;");
            }
        } else {
            statusLabel.setText("WAITING FOR ROOM MASTER TO START...");
            startButton.setDisable(true); // Matikan tombol start
            // Style Tombol Mati (Abu-abu transparan)
            startButton.setStyle(
                    "-fx-background-color: transparent; -fx-text-fill: #888888; -fx-border-color: #888888; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-padding: 10 20;");
        }

        int i = 1;
        playerContainer.getChildren().clear();
        for (HashMap.Entry<Integer, Player> entry : room.getPlayers().entrySet()) {
            String name = entry.getValue().getName();
            if (entry.getValue().getId() == room.getHost().getId()) {
                name += " (ROOM MASTER)";
            }
            if (entry.getValue().getId() == PlayerSocket.getCurrentPlayer().getId()) {
                name += " (YOU)";
            }
            addPlayerToView(i, name);
            i++;
        }
    }

    @FXML
    public void initialize() {
        joinRoomHandler = msg -> {
            try {
                String[] playerParts = msg.split(",");
                int playerId = Integer.parseInt(playerParts[0]);
                String playerName = playerParts[1];

                if (room == null) {
                    System.out.println("Room is null in joinRoomHandler");
                    return;
                }
                room.getPlayers().put(playerId,
                        new Player(playerId, playerName, Player.PlayerType.NORMAL));
                Platform.runLater(() -> {
                    if (room.getPlayers().size() > 1 && amIRoomMaster) {
                        statusLabel.setText("YOU ARE THE ROOM MASTER. READY TO START!");
                        startButton.setDisable(false); // Aktifkan tombol start
                        // Style Tombol Aktif (Hijau)
                        startButton.setStyle(
                                "-fx-background-color: #00ff41; -fx-text-fill: #000000; -fx-font-weight: bold; -fx-font-family: 'Consolas'; -fx-cursor: hand; -fx-font-size: 14; -fx-padding: 10 20;");
                    }
                    addPlayerToView(room.getPlayers().size(), playerName);
                });
            } catch (Exception e) {
                e.getStackTrace();
                System.out.println("BUST EVENT ERROR");
            }
        };

        leaveRoomHandler = msg -> {
            try {
                int playerId = Integer.parseInt(msg);

                if (room == null) {
                    System.out.println("Room is null in leaveRoomHandler");
                    return;
                }
                Player removedPlayer = room.getPlayers().remove(playerId);
                if (removedPlayer != null) {
                    Platform.runLater(() -> {
                        playerContainer.getChildren().clear();
                        int i = 1;
                        for (HashMap.Entry<Integer, Player> entry : room.getPlayers().entrySet()) {
                            String name = entry.getValue().getName();
                            if (entry.getValue().getId() == room.getHost().getId()) {
                                name += " (ROOM MASTER)";
                            }
                            if (entry.getValue().getId() == PlayerSocket.getCurrentPlayer().getId()) {
                                name += " (YOU)";
                            }
                            addPlayerToView(i, name);
                            i++;
                        }
                        if (room.getPlayers().size() <= 1 && amIRoomMaster) {
                            statusLabel.setText("YOU ARE THE ROOM MASTER. WAITING FOR PLAYERS...");
                            startButton.setDisable(true); // Matikan tombol start
                            // Style Tombol Mati (Abu-abu transparan)
                            startButton.setStyle(
                                    "-fx-background-color: transparent; -fx-text-fill: #888888; -fx-border-color: #888888; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-padding: 10 20;");

                        }
                    });
                }
            } catch (Exception e) {
                e.getStackTrace();
                System.out.println("BUST EVENT ERROR");
            }
        };

        startRoomHandler = msg -> {
            Platform.runLater(() -> {
                try {
                    BusEvent.unsubscribe("JOIN_ROOM", joinRoomHandler);
                    BusEvent.unsubscribe("LEAVE_ROOM", leaveRoomHandler);
                    BusEvent.unsubscribe("ROOM_STARTED", startRoomHandler);
                    String[] stringParts = msg.split("\\|");
                    String roomString = stringParts[0];
                    String[] roomParts = roomString.split(",");
                    int turn = Integer.parseInt(roomParts[2]);
                    room = new Room(Integer.parseInt(roomParts[0]), roomParts[1], new Player(0, "", null));
                    room.getPlayers().clear();
                    String playerString = String.join( "|", Arrays.copyOfRange(stringParts, 1, stringParts.length) );
                    String[] playerEntries = playerString.split("\\|");
                    for (String playerEntry : playerEntries) {
                        String[] playerParts = playerEntry.split(",");
                        int playerId = Integer.parseInt(playerParts[0]);
                        String playerName = playerParts[1];
                        Player.PlayerColor playerColor = Player.PlayerColor.valueOf(playerParts[2]);
                        Player player = new Player(playerId, playerName, Player.PlayerType.NORMAL);
                        player.setColor(playerColor);
                        room.getPlayers().put(playerId,
                                player);
                    }
                    Stage stage = (Stage) startButton.getScene().getWindow();
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/pages/GamePlay.fxml"));
                    Parent root = loader.load();
                    GamePlayController controller = loader.getController();
                    controller.initData(room, turn);
                    Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
                    stage.setScene(scene);
                } catch (Exception e) {
                    e.printStackTrace();
                    System.err.println("Gagal memulai game: " + e.getMessage());
                }
            });
        };

        BusEvent.subscribe("JOIN_ROOM", joinRoomHandler);
        BusEvent.subscribe("LEAVE_ROOM", leaveRoomHandler);
        BusEvent.subscribe("ROOM_STARTED", startRoomHandler);
    }

    // Method pembantu untuk membuat Label nama pemain
    private void addPlayerToView(int number, String name) {
        Label playerLabel = new Label(number + ". " + name);
        playerLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-family: 'Consolas'; -fx-font-size: 16;");
        // Tambahkan sedikit padding biar rapi
        playerLabel.setPadding(new Insets(5, 0, 5, 10));
        playerContainer.getChildren().add(playerLabel);
    }

    // Aksi Tombol Leave (Kembali ke Room List)
    @FXML
    private void handleLeaveRoom() {
        try {
            System.out.println("Leaving room...");

            // Send leave room request to server
            PlayerSocket.leaveRoom(room.getId());

            if (room.getPlayers().size() <= 1) {
                System.out.println("Room is empty after leaving. Deleting room...");
            }

            Stage stage = (Stage) roomNameLabel.getScene().getWindow();
            Parent root = FXMLLoader.load(getClass().getResource("/pages/RoomList.fxml"));
            Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Error leaving room: " + e.getMessage());
        }
    }

    // Aksi Tombol Start (Hanya bisa diklik oleh Room Master)
    @FXML
    private void handleStartGame() {
        try {
            PlayerSocket.startRoom(room.getId());
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Gagal memulai game: " + e.getMessage());
        }
    }
}