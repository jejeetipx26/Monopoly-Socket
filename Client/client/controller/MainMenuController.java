package client.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent; 
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;

public class MainMenuController {

    @FXML
    private Label menuPlay;

    @FXML
    private Label menuAbout;

    @FXML
    private Label menuExit;

    @FXML
    private TextArea asciiTitle;

    @FXML
    private void initialize() {
        // Set Text ASCII
        asciiTitle.setText(
        """
░███     ░███    ░███    ░██████░███    ░██         ░███     ░███ ░██████████ ░███    ░██ ░██     ░██ 
░████   ░████   ░██░██     ░██  ░████   ░██         ░████   ░████ ░██         ░████   ░██ ░██     ░██ 
░██░██ ░██░██  ░██  ░██    ░██  ░██░██  ░██         ░██░██ ░██░██ ░██         ░██░██  ░██ ░██     ░██ 
░██ ░████ ░██ ░█████████   ░██  ░██ ░██ ░██         ░██ ░████ ░██ ░█████████  ░██ ░██ ░██ ░██     ░██ 
░██  ░██  ░██ ░██    ░██   ░██  ░██  ░██░██         ░██  ░██  ░██ ░██         ░██  ░██░██ ░██     ░██ 
░██       ░██ ░██    ░██   ░██  ░██   ░████         ░██       ░██ ░██         ░██   ░████  ░██   ░██  
░██       ░██ ░██    ░██ ░██████░██    ░███         ░██       ░██ ░██████████ ░██    ░███   ░██████   
        """
        );

        // Hover 
        setupHover(menuPlay);
        setupHover(menuAbout);
        setupHover(menuExit);

        // Click 
        menuPlay.setOnMouseClicked(event -> openCreateUser()); 
        menuAbout.setOnMouseClicked(e -> openAbout());
        menuExit.setOnMouseClicked(e -> onExit());
    }

    private void setupHover(Label label) {
        label.setOnMouseEntered(e ->
                label.setStyle("-fx-text-fill: #00ff66; -fx-font-family: 'Consolas'; -fx-font-size: 14;")
        );
        label.setOnMouseExited(e ->
                label.setStyle("-fx-text-fill: #ffffff; -fx-font-family: 'Consolas'; -fx-font-size: 14;")
        );
    }

    private void openAbout() {
        try {
            Stage stage = (Stage) menuAbout.getScene().getWindow();
            Parent root = FXMLLoader.load(getClass().getResource("/pages/About.fxml")); 
            Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
            stage.setScene(scene);
        } catch (Exception ex) {
            ex.printStackTrace();
            System.out.println("Failed to open file");
        }
    }

    private void openCreateUser() {
        try {
            Stage stage = (Stage) menuPlay.getScene().getWindow();
            Parent root = FXMLLoader.load(getClass().getResource("/pages/CreateUser.fxml"));

            Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to open file CreateUser.fxml"); 
        }
    }

    private void onExit() {
        System.out.println("Exiting...");
        System.exit(0);
    }
}