package client.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.concurrent.CompletableFuture;

import client.model.Room;
import client.playerSocket.BusEvent;
import client.playerSocket.PlayerSocket;

public class CreateRoomController {

    @FXML
    private TextField roomNameField;

    @FXML
    private Label errorCreateRoom;

    @FXML
    private Label asciiCreateRoom;

    @FXML
    public void initialize() {
        asciiCreateRoom.setText(
                """
                          ░██████  ░█████████  ░██████████    ░███    ░██████████░██████████        ░█████████    ░██████     ░██████   ░███     ░███
                         ░██   ░██ ░██     ░██ ░██           ░██░██       ░██    ░██                ░██     ░██  ░██   ░██   ░██   ░██  ░████   ░████
                        ░██        ░██     ░██ ░██          ░██  ░██      ░██    ░██                ░██     ░██ ░██     ░██ ░██     ░██ ░██░██ ░██░██
                        ░██        ░█████████  ░█████████  ░█████████     ░██    ░█████████         ░█████████  ░██     ░██ ░██     ░██ ░██ ░████ ░██
                        ░██        ░██   ░██   ░██         ░██    ░██     ░██    ░██                ░██   ░██   ░██     ░██ ░██     ░██ ░██  ░██  ░██
                         ░██   ░██ ░██    ░██  ░██         ░██    ░██     ░██    ░██                ░██    ░██   ░██   ░██   ░██   ░██  ░██       ░██
                          ░██████  ░██     ░██ ░██████████ ░██    ░██     ░██    ░██████████        ░██     ░██   ░██████     ░██████   ░██       ░██

                                    """);
    }

    @FXML
    public void handleCreateRoom() {
        String roomName = roomNameField.getText();

        if (roomName == null || roomName.trim().isEmpty()) {
            errorCreateRoom.setText("ERROR: ROOM NAME CANNOT BE EMPTY");
            return;
        }

        try {
            System.out.println("Room Created: " + roomName);
            CompletableFuture<String> future = BusEvent.sendRequest("ROOM_CREATED");
            PlayerSocket.createRoom(roomName);
            future.thenAccept(response -> {
                Platform.runLater(() -> {
                    String[] parts = response.split("\\|");
                    int roomId = Integer.parseInt(parts[0]);
                    Room room = new Room(roomId, roomName, PlayerSocket.getCurrentPlayer());
                    Stage stage = (Stage) roomNameField.getScene().getWindow();
                    try {
                        FXMLLoader loader = new FXMLLoader(getClass().getResource("/pages/RoomLobby.fxml"));
                        Parent root = loader.load();
                        RoomLobbyController controller = loader.getController();
                        controller.initData(room);
                        Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
                        stage.setScene(scene);
                    } catch (Exception e) {
                        errorCreateRoom.setText("CANNOT CREATE ROOM");
                    }
                });
            });

        } catch (Exception e) {
            e.printStackTrace();
            errorCreateRoom.setText("SCANNOT CREATE ROOM");
        }
    }

    @FXML
    public void backCreateRoom() {
        try {
            Stage stage = (Stage) roomNameField.getScene().getWindow();
            Parent root = FXMLLoader.load(getClass().getResource("/pages/RoomList.fxml"));

            Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}