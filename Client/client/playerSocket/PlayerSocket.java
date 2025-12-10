package client.playerSocket;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.*;
import java.util.HashMap;

import client.model.Player;
import client.model.Room;
import client.model.Tile;

public class PlayerSocket {
    private static BusEvent busEvent;
    private static Socket socket;
    private static PrintWriter out;
    private static HashMap<Integer, Room> rooms;
    private static Player currentPlayer;

    PlayerSocket() throws IOException {
        PlayerSocket.socket = new Socket("192.168.1.7", 5000);
        PlayerSocket.socket.setKeepAlive(true);
        PlayerSocket.out = new PrintWriter(socket.getOutputStream(), true);
    }

    public static void start() throws IOException {
        new PlayerSocket();
        busEvent = new BusEvent(socket);
        busEvent.start();
        System.out.println("Connected to Server");
    }

    public static void close() throws IOException {
        out.println("DISCONNECT");
        socket.close();
        busEvent.stopRunning();
        System.out.println("Disconnected from Server");
    }

    // Create Player
    public static void createPlayer(String name) throws IOException {
        out.println("CREATE_PLAYER|" + name + "|" + Player.PlayerType.NORMAL);
    }

    // List Rooms
    public static void listRooms() throws IOException {
        out.println("LIST_ROOMS");
    }

    // Create Room
    public static void createRoom(String roomName) throws IOException {
        out.println("CREATE_ROOM|" + roomName);
    }

    // Leave Room
    public static void leaveRoom(int roomId) throws IOException {
        out.println("LEAVE_ROOM|" + roomId);
    }

    // Leave Game
    public static void leaveGame(int roomId, int playerId) throws IOException {
        out.println("LEAVE_GAME|" + playerId + "|" + roomId);
    }

    // Join Room
    public static void joinRoom(int roomId) throws IOException {
        out.println("JOIN_ROOM|" + roomId);
    }

    // Start Game
    public static void startRoom(int roomId) throws IOException {
        out.println("START_ROOM|" + roomId);
    }

    // Roll Dice
    public static void rollDice() throws IOException {
        out.println("ROLL_DICE|" + currentPlayer.getId());
    }

    // NEXT TURN
    public static void nextTurn() throws IOException {
        out.println("NEXT_TURN");
    }

    // Buy Property
    public static void buyProperty(int playerId, Tile tile) throws IOException {
        out.println("BUY_TILE|" +   playerId + "|" + tile.getId());
    }

    // Pay Rent
    public static void payRent(int playerId, int ownerId, int amount) throws IOException {
        out.println("PAY_RENT|" + playerId + "|" + ownerId + "|" + amount);
    }

    // Getter
    public static HashMap<Integer, Room> getRooms() {
        return rooms;
    }

    public static Player getCurrentPlayer() {
        return currentPlayer;
    }
    public static void setCurrentPlayer(Player player) {
        currentPlayer = player;
    }
}