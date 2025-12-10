package client.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;

import client.model.Player;
import client.model.Room;
import client.playerSocket.BusEvent;
import client.playerSocket.PlayerSocket;

public class RoomListController {

    @FXML
    private VBox roomContainer;

    @FXML
    private Label asciiRoomList;

    @FXML
    private Label errorLabel;

    @FXML
    public void initialize() {
        try {
            CompletableFuture<String> future = BusEvent.sendRequest("ROOMS_LIST");
            PlayerSocket.listRooms();
            future.thenAccept(response -> {
                Platform.runLater(() -> {

                    String[] roomEntries = response.split("\\|");
                    for (String roomEntry : roomEntries) {
                        if (roomEntry.equals("EMPTY") || roomEntry.isEmpty()) {
                            System.out.println("No rooms available");
                            Label noRoomsLabel = new Label("No rooms available. Create one!");
                            noRoomsLabel
                                    .setStyle(
                                            "-fx-text-fill: #ffffff; -fx-font-family: 'Consolas'; -fx-font-size: 14;");
                            roomContainer.getChildren().add(noRoomsLabel);
                        }

                        String[] roomInfo = roomEntry.split(",");
                        if (roomInfo.length < 3) {
                            continue;
                        }

                        int roomId = Integer.parseInt(roomInfo[0].trim());
                        String roomName = roomInfo[1].trim();
                        int hostId = Integer.parseInt(roomInfo[2].trim());
                        String hostName = roomInfo[3].trim();
                        int currentPlayers = Integer.parseInt(roomInfo[4].trim());
                        Player host = new Player(hostId, hostName, Player.PlayerType.RM);
                        Room room = new Room(roomId, roomName, host);

                        HBox roomItem = createRoomItem(room, currentPlayers, 4);
                        roomContainer.getChildren().add(roomItem);
                    }
                    System.out.println("Loaded rooms: " + roomEntries.length);
                });
            });
        } catch (IOException e) {
            e.getStackTrace();
        }

        asciiRoomList.setText(
                """
                        ░█████████    ░██████     ░██████   ░███     ░███    ░██         ░██████  ░██████   ░██████████
                        ░██     ░██  ░██   ░██   ░██   ░██  ░████   ░████    ░██           ░██   ░██   ░██      ░██
                        ░██     ░██ ░██     ░██ ░██     ░██ ░██░██ ░██░██    ░██           ░██  ░██             ░██
                        ░█████████  ░██     ░██ ░██     ░██ ░██ ░████ ░██    ░██           ░██   ░████████      ░██
                        ░██   ░██   ░██     ░██ ░██     ░██ ░██  ░██  ░██    ░██           ░██          ░██     ░██
                        ░██    ░██   ░██   ░██   ░██   ░██  ░██       ░██    ░██           ░██   ░██   ░██      ░██
                        ░██     ░██   ░██████     ░██████   ░██       ░██    ░██████████ ░██████  ░██████       ░██
                                    """);
    }

    private HBox createRoomItem(Room room, int current, int max) {
        HBox hbox = new HBox();
        hbox.setAlignment(Pos.CENTER_LEFT);
        hbox.setPadding(new Insets(15));
        hbox.setSpacing(20);

        hbox.setStyle("-fx-border-color: #ffffff; -fx-border-width: 1; -fx-background-color: #0d0d0d;");

        // Nama Room
        Label nameLabel = new Label(room.getName());
        nameLabel.setStyle(
                "-fx-text-fill: #ffffff; -fx-font-family: 'Consolas'; -fx-font-size: 16; -fx-font-weight: bold;");
        nameLabel.setPrefWidth(200);

        // Kapasitas MAKS.4
        Label capacityLabel = new Label(current + "/" + max);
        capacityLabel.setStyle("-fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 14;");

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

        // Status room
        Circle statusDot = new Circle(5);
        if (current >= max) {
            statusDot.setFill(javafx.scene.paint.Color.RED); // penuh
        } else {
            statusDot.setFill(javafx.scene.paint.Color.web("#00ff41")); // dak penuh
        }

        hbox.getChildren().addAll(nameLabel, spacer, capacityLabel, statusDot);

        hbox.setOnMouseEntered(e -> hbox.setStyle(
                "-fx-border-color: #00ff41; -fx-border-width: 1; -fx-background-color: #1a1a1a; -fx-cursor: hand;"));
        hbox.setOnMouseExited(
                e -> hbox.setStyle("-fx-border-color: #ffffff; -fx-border-width: 1; -fx-background-color: #0d0d0d;"));

        // Add click event to join room
        hbox.setOnMouseClicked(e -> {
            // 2. LOGIKA PENGECEKAN PENUH DISINI
            if (current >= max) {
                // Tampilkan pesan error jika penuh
                if (errorLabel != null) {
                    errorLabel.setText("!!! ROOM PENUH (" + current + "/" + max + ") !!!");
                }
                System.out.println("Room Full, cannot join.");
                return; // STOP DISINI, JANGAN LANJUT KE JOIN
            }
            if (errorLabel != null) {
                errorLabel.setText("");
            }

            try {
                // Join room and get updated room info from server
                CompletableFuture<String> future = BusEvent.sendRequest("JOIN_ROOM");
                PlayerSocket.joinRoom(room.getId());
                future.thenAccept((response) -> {
                    Platform.runLater(() -> {
                        String[] playerParts = response.split(",");
                        int playerId = Integer.parseInt(playerParts[0]);
                        String name = playerParts[1];
                        room.getPlayers().put(playerId,
                                new Player(playerId, name, Player.PlayerType.NORMAL));
                        Room updatedRoom = room;
                        try {
                            Stage stage = (Stage) roomContainer.getScene().getWindow();
                            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pages/RoomLobby.fxml"));
                            Parent root = loader.load();
                            RoomLobbyController controller = loader.getController();
                            controller.initData(updatedRoom);
                            Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
                            stage.setScene(scene);
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    });
                });
            } catch (IOException ex) {
                ex.printStackTrace();
                System.err.println("Error joining room: " + ex.getMessage());
            }
        });

        return hbox;
    }

    @FXML
    private void createRoom() {
        try {
            Stage stage = (Stage) roomContainer.getScene().getWindow();
            Parent root = FXMLLoader.load(getClass().getResource("/pages/CreateRoom.fxml"));
            Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void backBack() {
        try {
            PlayerSocket.close();
            Stage stage = (Stage) roomContainer.getScene().getWindow();
            Parent root = FXMLLoader.load(getClass().getResource("/pages/MainMenu.fxml"));
            Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}