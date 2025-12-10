package client.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

public class AboutController {

    @FXML
    private Label asciiAbout;

    @FXML
    public void initialize() {

        asciiAbout.setText(
"""
   ░███    ░████████     ░██████   ░██     ░██ ░██████████
  ░██░██   ░██    ░██   ░██   ░██  ░██     ░██     ░██    
 ░██  ░██  ░██    ░██  ░██     ░██ ░██     ░██     ░██    
░█████████ ░████████   ░██     ░██ ░██     ░██     ░██    
░██    ░██ ░██     ░██ ░██     ░██ ░██     ░██     ░██    
░██    ░██ ░██     ░██  ░██   ░██   ░██   ░██      ░██    
░██    ░██ ░█████████    ░██████     ░██████       ░██    
                                                             

 ------------------------------------------------------------
   GAME INFORMATION
 ------------------------------------------------------------
   Dibuat oleh   : JEANNE SEPTIANI dan MUHAMAD ALIF JIAN
   Tema          : Monopoly +62
   Engine        : Java + JavaFX
   Version       : 1.0.0
   Tahun         : 2025

   Deskripsi:
   Game Monopoly ini dibuat dengan tujuan sebagai syarat memenuhi 
   tugas akhir Mata Kuliah Pemrograman Socket. 
   
   Selamat Bermain ENJOYY!!!😍(❁´◡`❁)

 ------------------------------------------------------------
   PRESS << BACK TO MAIN MENU
 ------------------------------------------------------------
"""
        );
    }

    @FXML
    public void goBack() {
        try {
            Stage stage = (Stage) asciiAbout.getScene().getWindow();
            Parent root = FXMLLoader.load(getClass().getResource("/pages/MainMenu.fxml"));

            Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}