package client.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.geometry.Pos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

// IMPORT MODEL
import client.model.Tiles;
import client.playerSocket.BusEvent;
import client.playerSocket.PlayerSocket;
import client.model.Room;
import client.model.Tile;
import client.model.Player;

public class GamePlayController {

    private Room room;
    private Consumer<String> turnHandler;
    private Consumer<String> playerMoveHandler;
    private Consumer<String> boughtTileHandler;
    private Consumer<String> payRentHandler;
    private Consumer<String> leaveGameHandler;
    private Consumer<String> bankruptHandler;
    private int currentTurn;
    private boolean lockPayRent = false;

    @FXML
    private GridPane boardGrid;
    @FXML
    private TextArea gameLog;
    @FXML
    private Button rollButton;
    @FXML
    private Button buyButton;
    @FXML
    private Button payButton;
    @FXML
    private Button nextButton;
    @FXML
    private Label diceResultLabel;
    @FXML
    private VBox playerCard0;
    @FXML
    private VBox playerCard1;
    @FXML
    private VBox playerCard2;
    @FXML
    private VBox playerCard3;

    private ArrayList<Tile> allTiles;
    private HashMap<Integer, StackPane> tilePanes = new HashMap<>(); // Store references to tiles
    private HashMap<Integer, Circle> playerMarkers = new HashMap<>(); // Store player position markers

    public void initData(Room room, int turn) {
        this.room = room;
        this.currentTurn = turn;
        log("It's your turn! " + room.getPlayers().get(turn).getName());

        setupPlayerCards();
        updatePlayerPositions();
        updateButtonRoll();
        updateButtonNext();
    }

    @FXML
    public void initialize() {
        // Load Data Tiles
        Tiles tilesLoader = new Tiles();
        this.allTiles = tilesLoader.getTiles();

        if (allTiles.isEmpty()) {
            log("WARNING: CSV Data is empty or not found. Using empty board.");
        } else {
            log("System Loaded: " + allTiles.size() + " sectors ready.");
        }

        generateBoard();

        turnHandler = (msg) -> {
            Platform.runLater(() -> {
                this.currentTurn = Integer.parseInt(msg);
                gameLog.clear();
                log("It's your turn! Message: " + room.getPlayers().get(currentTurn).getName());
                updateButtonRoll();
                updateButtonNext();
            });
        };

        playerMoveHandler = (msg) -> {
            Platform.runLater(() -> {
                String[] parts = msg.split(",");
                int playerId = Integer.parseInt(parts[0]);
                int result = Integer.parseInt(parts[1]);
                int newPosition = Integer.parseInt(parts[2]);
                movePlayer(playerId, newPosition);
                Tile currenTiles = allTiles.get(newPosition);
                diceResultLabel.setText("Dice Result: " + result);
                log("Player " + room.getPlayers().get(playerId).getName() + " moved to " + currenTiles.getName());
                updateButtonBuy(currenTiles);
                updateButtonPay(currenTiles, playerId);
                updateButtonNext();
            });
        };

        boughtTileHandler = (msg) -> {
            Platform.runLater(() -> {
                String[] parts = msg.split(",");
                int playerId = Integer.parseInt(parts[0]);
                int tileId = Integer.parseInt(parts[1]);
                int newBalance = Integer.parseInt(parts[2]);
                Tile boughtTile = allTiles.get(tileId);
                boughtTile.setOwned(true);
                boughtTile.setOwnerId(playerId);
                buyProperty(playerId, boughtTile, newBalance);
                log("Player " + room.getPlayers().get(playerId).getName() + " bought a property. New Balance: $"
                        + newBalance);
                buyButton.setStyle(
                        "-fx-background-color: #555555; -fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
                buyButton.setOnMouseClicked(null);
                setupPlayerAsset();
            });
        };

        payRentHandler = (msg -> {
            Platform.runLater(() -> {
                String[] parts = msg.split("\\|");
                int playerId = Integer.parseInt(parts[0]);
                int ownerId = Integer.parseInt(parts[1]);
                int amount = Integer.parseInt(parts[2]);

                Player player = room.getPlayers().get(playerId);
                Player owner = room.getPlayers().get(ownerId);
                player.setBalance(player.getBalance() - amount);
                owner.setBalance(owner.getBalance() + amount);

                log("Player " + player.getName() + " paid rent of $" + amount + " to " + owner.getName());
                payButton.setStyle(
                        "-fx-background-color: #555555; -fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
                payButton.setOnMouseClicked(null);
                lockPayRent = false;
                setupPlayerCards();
                updateButtonNext();
            });
        });

        leaveGameHandler = (msg) -> {
            Platform.runLater(() -> {
                try {
                    String[] parts = msg.split("\\|");
                    int playerId = Integer.parseInt(parts[0]);
                    room.getPlayers().remove(playerId);
                    log("Player " + playerId + " has left the game.");
                    if (room.getPlayers().size() <= 1) {
                        log("Not enough players. The game will end.");
                        log("Congrats to " + room.getPlayers().values().iterator().next().getName()
                                + " for winning the game!");
                        log("Click Leave Room button to complete this room");
                    } else {
                        if (this.currentTurn == playerId) {
                            // If the leaving player is the current turn, move to next turn
                            PlayerSocket.nextTurn();
                        }
                        updateButtonNext();
                        updateButtonRoll();
                        updatePlayerPositions();
                        setupPlayerAsset();
                        setupPlayerCards();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        };

        bankruptHandler = msg -> {
            Platform.runLater(() -> {
                try {
                    int playerId = Integer.parseInt(msg);
                    Player bankruptPlayer = room.getPlayers().get(playerId);
                    log("Player " + bankruptPlayer.getName() + " has gone bankrupt and is removed from the game.");

                    // Transfer properties back to unowned state
                    for (Tile tile : bankruptPlayer.getAsset()) {
                        tile.setOwned(false);
                        tile.setOwnerId(-1); // No owner
                    }

                    room.getPlayers().remove(playerId);
                    setupPlayerAsset();
                    setupPlayerCards();
                    updatePlayerPositions();
                    updateButtonNext();
                    updateButtonRoll();

                    if (room.getPlayers().size() <= 1) {
                        log("Not enough players. The game will end.");
                        log("Congrats to " + room.getPlayers().values().iterator().next().getName()
                                + " for winning the game!");
                        log("Click Leave Room button to complete this room");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        };

        BusEvent.subscribe("TURN", turnHandler);
        BusEvent.subscribe("DICE_RESULT", playerMoveHandler);
        BusEvent.subscribe("TILE_BOUGHT", boughtTileHandler);
        BusEvent.subscribe("RENT_PAID", payRentHandler);
        BusEvent.subscribe("LEAVE_GAME", leaveGameHandler);
        BusEvent.subscribe("BANKRUPT", bankruptHandler);
    }

    private void updateButtonRoll() {
        if (currentTurn != PlayerSocket.getCurrentPlayer().getId()) {
            rollButton.setStyle(
                    "-fx-background-color: #555555; -fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
            rollButton.setText("WAIT FOR YOUR TURN");
            rollButton.setOnMouseClicked(null);
        } else {
            rollButton.setStyle(
                    "-fx-background-color: #00ff41; -fx-text-fill: #000000; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
            rollButton.setText("ROLL DICE");
            rollButton.setOnMouseClicked(event -> {
                try {
                    PlayerSocket.rollDice();
                    rollButton.setOnMouseClicked(null);
                    rollButton.setStyle(
                            "-fx-background-color: #555555; -fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
                    rollButton.setText("END YOUR TURN");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });

        }
    }

    private void updateButtonBuy(Tile tile) {
        if (currentTurn != PlayerSocket.getCurrentPlayer().getId()) {
            buyButton.setStyle("-fx-background-color: #555555; -fx-text-fill: #aaaaaa;");
            buyButton.setOnMouseClicked(null);
            return;
        }
        if ((tile.getType().equalsIgnoreCase("property") || tile.getType().equalsIgnoreCase("rail")
                || tile.getType().equalsIgnoreCase("utility"))
                && !tile.isOwned()) {
            System.out.println(tile.getType() + " is available for purchase." + tile.isOwned());
            int price = tile.getPrice();
            buyButton.setStyle(
                    "-fx-background-color: #00ff41; -fx-text-fill: #000000; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
            buyButton.setText("[ BUY ]" + " $" + price);
            buyButton.setOnMouseClicked(event -> {
                try {
                    CompletableFuture<String> future = BusEvent.sendRequest("TILE_BOUGHT");
                    PlayerSocket.buyProperty(room.getPlayers().get(currentTurn).getId(), tile);
                    future.thenAccept(response -> {
                        Platform.runLater(() -> {
                            if (response.equals("FAIL")) {
                                log("Cannot buy this property.");
                                buyButton.setStyle(
                                        "-fx-background-color: #555555; -fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
                                buyButton.setOnMouseClicked(null);
                            }
                        });
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }
    }

    private void updateButtonPay(Tile tile, int playerId) {
        Player currentPlayer = room.getPlayers().get(playerId);

        if (tile.isOwned() && !currentPlayer.getAsset().contains(tile) && tile.getOwnerId() != playerId) {
            lockPayRent = true;
            int rent = tile.getRent();
            Player owner = room.getPlayers().get(tile.getOwnerId());
            log("Player " + room.getPlayers().get(playerId).getName() + " landed on owned property: "
                    + tile.getName() + "rent: $" + tile.getRent());
            payButton.setStyle(
                    "-fx-background-color: #ff4444; -fx-text-fill: #ffffff; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center; -fx-font-weight: bold;");
            payButton.setText("[ PAY RENT ] $" + rent);
            payButton.setOnMouseClicked(event -> {
                try {
                    PlayerSocket.payRent(playerId, tile.getOwnerId(), rent);
                    log("Paying $" + rent + " to " + owner.getName());

                    // Disable button after payment
                    payButton.setStyle(
                            "-fx-background-color: #555555; -fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
                    payButton.setText("[ PAY RENT ]");
                    payButton.setOnMouseClicked(null);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        } else {
            payButton.setStyle(
                    "-fx-background-color: #555555; -fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
            payButton.setText("[ PAY RENT ]");
            payButton.setOnMouseClicked(null);
        }
    }

    public void updateButtonNext() {
        if (this.currentTurn != PlayerSocket.getCurrentPlayer().getId() || lockPayRent) {
            nextButton.setStyle(
                    "-fx-background-color: #555555; -fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
            nextButton.setText("WAIT FOR YOUR TURN");
            nextButton.setOnMouseClicked(null);
        } else {
            nextButton.setStyle(
                    "-fx-background-color: #caeb23ff; -fx-text-fill: #000000; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-alignment: center;");
            nextButton.setText("END TURN");
            nextButton.setOnMouseClicked(event -> {
                try {
                    PlayerSocket.nextTurn();
                    nextButton.setOnMouseClicked(null);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }
    }

    private void setupPlayerAsset() {
        if (room == null)
            return;

        // Define player colors
        String[] colors = { "#00ff41", "#0088ff", "#ff4444", "#ffff00" };

        // Update each tile to show ownership
        for (Map.Entry<Integer, Player> entry : room.getPlayers().entrySet()) {
            Player player = entry.getValue();
            String playerColor = colors[player.getColor().ordinal()];
            System.out.println("Checking assets for player: " + player.getName());
            for (Tile tile : player.getAsset()) {
                // Find the tile index in allTiles
                int tileIndex = allTiles.indexOf(tile);
                if (tileIndex >= 0) {
                    System.out.println("MARKING>>");
                    StackPane tilePane = tilePanes.get(tileIndex);
                    if (tilePane != null) {
                        // Add ownership marker at the bottom of the tile
                        Label ownerMarker = new Label("█");
                        ownerMarker.setStyle(
                                "-fx-text-fill: " + playerColor + "; -fx-font-size: 16; -fx-font-weight: bold;");
                        ownerMarker.setAlignment(Pos.BOTTOM_CENTER);
                        StackPane.setAlignment(ownerMarker, Pos.BOTTOM_CENTER);

                        // Remove old ownership markers if any
                        tilePane.getChildren()
                                .removeIf(node -> node instanceof Label && ((Label) node).getText().equals("█"));

                        tilePane.getChildren().add(ownerMarker);
                    }
                }
            }
        }
    }

    private void setupPlayerCards() {
        if (room == null)
            return;

        // Card order: Left-Top, Right-Top, Bottom-Right, Left-Bottom
        VBox[] playerCards = { playerCard0, playerCard1, playerCard2, playerCard3 };
        String[] colors = { "#00ff41", "#0088ff", "#ff4444", "#ffff00" };
        String[] bgColors = { "rgba(0, 255, 65, 0.2)", "rgba(0, 136, 255, 0.2)",
                "rgba(255, 68, 68, 0.2)", "rgba(255, 255, 0, 0.2)" };

        int cardIndex = 0;
        for (Map.Entry<Integer, Player> entry : room.getPlayers().entrySet()) {
            if (cardIndex >= 4)
                break;

            Player player = entry.getValue();
            boolean isCurrentPlayer = (player.getId() == PlayerSocket.getCurrentPlayer().getId());
            Player.PlayerColor color = player.getColor();
            VBox card = playerCards[cardIndex];

            if (card != null) {
                card.getChildren().clear();
                card.setVisible(true);

                card.setStyle("-fx-background-color: " + bgColors[color.ordinal()] +
                        "; -fx-border-color: " + colors[color.ordinal()] +
                        "; -fx-border-width: 2; -fx-padding: 10; -fx-background-radius: 5; -fx-border-radius: 5;");

                // Player name
                Label nameLabel = new Label(player.getName());
                if (isCurrentPlayer) {
                    nameLabel.setText(nameLabel.getText() + " (You)");
                }
                nameLabel.setStyle("-fx-text-fill: " + colors[color.ordinal()] +
                        "; -fx-font-family: 'Consolas'; -fx-font-size: 14; -fx-font-weight: bold;");

                // Player balance
                Label balanceLabel = new Label("$" + player.getBalance());
                balanceLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-family: 'Consolas'; -fx-font-size: 12;");

                // Player position
                Label positionLabel = new Label("Position: " + player.getPosition());
                positionLabel.setStyle("-fx-text-fill: #aaaaaa; -fx-font-family: 'Consolas'; -fx-font-size: 10;");

                card.getChildren().addAll(nameLabel, balanceLabel, positionLabel);
            }

            cardIndex++;
        }

        // Hide unused cards
        for (int i = cardIndex; i < 4; i++) {
            if (playerCards[i] != null) {
                playerCards[i].setVisible(false);
            }
        }
    }

    private void updatePlayerPositions() {
        if (room == null)
            return;

        for (Circle marker : playerMarkers.values()) {
            StackPane parent = (StackPane) marker.getParent();
            if (parent != null) {
                parent.getChildren().remove(marker);
            }
        }
        playerMarkers.clear();

        // Define colors for each player
        Color[] playerColors = {
                Color.web("#00ff41"), // Green
                Color.web("#0088ff"), // Blue
                Color.web("#ff4444"), // Red
                Color.web("#ffff00") // Yellow
        };

        int colorIndex = 0;
        for (Map.Entry<Integer, Player> entry : room.getPlayers().entrySet()) {
            if (colorIndex >= 4)
                break;

            Player player = entry.getValue();
            int position = player.getPosition();

            // Get the tile pane at this position
            StackPane tilePane = tilePanes.get(position);
            if (tilePane != null) {
                // Create player marker
                Circle marker = new Circle(8);
                marker.setFill(playerColors[player.getColor().ordinal()]);
                marker.setStroke(Color.WHITE);
                marker.setStrokeWidth(1);

                // Position marker based on how many players are on same tile
                double offsetX = (colorIndex % 2 == 0) ? -10 : 10;
                double offsetY = (colorIndex < 2) ? -10 : 10;
                marker.setTranslateX(offsetX);
                marker.setTranslateY(offsetY);

                tilePane.getChildren().add(marker);
                playerMarkers.put(player.getId(), marker);
            }

            colorIndex++;
        }
    }

    private void generateBoard() {
        for (int i = 0; i < 40; i++) {

            Tile tileData = null;
            if (i < allTiles.size()) {
                tileData = allTiles.get(i);
            }

            StackPane square = createSquare(i, tileData);
            tilePanes.put(i, square); // Store reference to the tile

            // Logika Grid 11x11
            int col = 0;
            int row = 0;

            if (i >= 0 && i <= 10) {
                // BAWAH
                row = 10;
                col = 10 - i;
            } else if (i > 10 && i <= 20) {
                // KIRI
                col = 0;
                row = 10 - (i - 10);
            } else if (i > 20 && i <= 30) {
                // ATAS
                row = 0;
                col = i - 20;
            } else if (i > 30 && i < 40) {
                // KANAN
                col = 10;
                row = i - 30;
            }

            boardGrid.add(square, col, row);
        }
    }

    private StackPane createSquare(int index, Tile tile) {
        StackPane stack = new StackPane();
        stack.setPrefSize(60, 60);
        stack.setMinSize(60, 60);

        String borderColor = "#444444";
        String baseColor = "#0d0d0d";

        if (tile != null) {
            String type = tile.getType().toLowerCase();
            if (type.contains("start"))
                borderColor = "#00ff41";
            else if (type.contains("jail"))
                borderColor = "#ff4444";
            else if (type.contains("free"))
                borderColor = "#ffffff";
            else if (type.contains("chance"))
                borderColor = "#ffff00";
            else if (type.contains("station"))
                borderColor = "#aaaaaa";
            else if (type.contains("property"))
                borderColor = "#0088ff";
            else if (type.contains("tax"))
                borderColor = "#ff8800";
        }

        String css = "-fx-border-color: " + borderColor + "; -fx-border-width: 1; -fx-background-color: " + baseColor
                + ";";
        stack.setStyle(css);

        VBox content = new VBox();
        content.setAlignment(Pos.CENTER);

        String nameText = (tile != null) ? tile.getName() : "Sector " + index;
        Label lblName = new Label(nameText);
        lblName.setStyle(
                "-fx-text-fill: #ffffff; -fx-font-size: 8; -fx-font-family: 'Consolas'; -fx-font-weight: bold;");
        lblName.setWrapText(true);
        lblName.setMaxWidth(55);
        lblName.setAlignment(Pos.CENTER);

        content.getChildren().add(lblName);

        if (tile != null && tile.getPrice() > 0) {
            Label lblPrice = new Label("$" + tile.getPrice());
            lblPrice.setStyle("-fx-text-fill: " + borderColor + "; -fx-font-size: 8; -fx-font-family: 'Consolas';");
            content.getChildren().add(lblPrice);
        }

        stack.getChildren().add(content);

        // Hover Effect
        stack.setOnMouseEntered(
                e -> stack.setStyle("-fx-border-color: #00ff41; -fx-border-width: 2; -fx-background-color: #1a1a1a;"));
        stack.setOnMouseExited(e -> stack.setStyle(css));

        return stack;
    }

    private void log(String msg) {
        gameLog.appendText("> " + msg + "\n");
    }

    // Player Actions

    public void buyProperty(int playerId, Tile tile, int newBalance) {
        if (room == null)
            return;

        Player player = room.getPlayers().get(playerId);
        if (player != null) {
            player.addAsset(tile);
            player.setBalance(newBalance);
            setupPlayerCards();
        }
    }

    public void movePlayer(int playerId, int newPosition) {
        if (room == null)
            return;

        Player player = room.getPlayers().get(playerId);
        if (player != null) {
            player.setPosition((short) newPosition);
            setupPlayerCards();
            updatePlayerPositions();
        }
    }

    @FXML
    public void handleLeave() {
        try {
            CompletableFuture<String> future = BusEvent.sendRequest("LEAVE_GAME");
            PlayerSocket.leaveGame(room.getId(), PlayerSocket.getCurrentPlayer().getId());
            future.thenAccept(msg -> {
                Platform.runLater(() -> {
                    try {
                        BusEvent.unsubscribe("TURN", turnHandler);
                        BusEvent.unsubscribe("DICE_RESULT", playerMoveHandler);
                        BusEvent.unsubscribe("TILE_BOUGHT", boughtTileHandler);
                        BusEvent.unsubscribe("RENT_PAID", payRentHandler);
                        BusEvent.unsubscribe("LEAVE_GAME", leaveGameHandler);
                        BusEvent.unsubscribe("BANKRUPT", bankruptHandler);

                        Stage stage = (Stage) boardGrid.getScene().getWindow();
                        Parent root = FXMLLoader.load(getClass().getResource("/pages/RoomList.fxml"));
                        Scene scene = new Scene(root, stage.getWidth(), stage.getHeight());
                        stage.setScene(scene);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}