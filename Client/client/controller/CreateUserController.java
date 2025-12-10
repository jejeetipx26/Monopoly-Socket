package client.controller;

import java.io.IOException;
import java.net.ConnectException;
import java.util.concurrent.CompletableFuture;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import client.model.Player;
import client.model.Player.PlayerColor;
import client.playerSocket.BusEvent;
import client.playerSocket.PlayerSocket;

public class CreateUserController {

    @FXML
    private TextField usernameField;

    @FXML
    private Label errorLabel;

    @FXML
    private Label asciiCreateUser;

    @FXML
    public void initialize() {
        asciiCreateUser.setText(
                """
                        ░█████████  ░██            ░███    ░██     ░██ ░██████████ ░█████████       ░███    ░██    ░███    ░███     ░███ ░██████████
                        ░██     ░██ ░██           ░██░██    ░██   ░██  ░██         ░██     ░██      ░████   ░██   ░██░██   ░████   ░████ ░██
                        ░██     ░██ ░██          ░██  ░██    ░██ ░██   ░██         ░██     ░██      ░██░██  ░██  ░██  ░██  ░██░██ ░██░██ ░██
                        ░█████████  ░██         ░█████████    ░████    ░█████████  ░█████████       ░██ ░██ ░██ ░█████████ ░██ ░████ ░██ ░█████████
                        ░██         ░██         ░██    ░██     ░██     ░██         ░██   ░██        ░██  ░██░██ ░██    ░██ ░██  ░██  ░██ ░██
                        ░██         ░██         ░██    ░██     ░██     ░██         ░██    ░██       ░██   ░████ ░██    ░██ ░██       ░██ ░██
                        ░██         ░██████████ ░██    ░██     ░██     ░██████████ ░██     ░██      ░██    ░███ ░██    ░██ ░██       ░██ ░██████████

                        """);
    }

    @FXML
    public void handleStartGame() {
        String name = usernameField.getText();

        if (name == null || name.trim().isEmpty()) {
            errorLabel.setText("ERROR: USERNAME CANNOT BE EMPTY!");
            return;
        }

        try {
            PlayerSocket.start();
            CompletableFuture<String> futureId = BusEvent.sendRequest("PLAYER_ID");
            PlayerSocket.createPlayer(name);
            futureId.thenAccept(response -> {
                Platform.runLater(() -> {
                    int id = Integer.parseInt(response);
                    PlayerSocket.setCurrentPlayer(
                            new Player(id, name, Player.PlayerType.NORMAL));
                    try {
                        Parent root = FXMLLoader.load(getClass().getResource("/pages/RoomList.fxml"));
                        Stage stage = (Stage) usernameField.getScene().getWindow();

                        Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
                        stage.setScene(scene);
                    } catch (Exception e) {
                        errorLabel.setText("CANNOT LOAD ROOM LIST");
                    }
                });
            });
        } catch (ConnectException ce) {
            errorLabel.setText("Couldn Connect To Server");
            return;
        } catch (IOException e) {
            e.printStackTrace();
            errorLabel.setText("CANNOT LOAD ROOM LIST");
            errorLabel.setStyle("-fx-text-fill: #ff0000; -fx-font-family: 'Consolas';");
            return;
        }
    }

    @FXML
    public void backMenu() {
        try {
            Stage stage = (Stage) asciiCreateUser.getScene().getWindow();
            Parent root = FXMLLoader.load(getClass().getResource("/pages/MainMenu.fxml"));
            Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}