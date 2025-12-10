package server;

import java.io.*;
import java.net.*;
import java.util.*;

import server.model.*;

public class Server {
    private static final int PORT = 5000;
    private static ServerSocket serverSocket;
    private static HashMap<Integer, Room> rooms = new HashMap<>();
    private static HashMap<Integer, Player> players = new HashMap<>();
    private static int nextPlayerId = 1;
    private static int nextRoomId = 1;
    private static Tiles boardTiles;

    public Server(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        boardTiles = new Tiles();
        System.out.println("Server started on port " + port);
        System.out.println("Loaded " + boardTiles.getTiles().size() + " tiles from CSV");
    }

    public static void start() throws IOException {
        new Server(PORT);
        System.out.println("Waiting for clients...");

        while (true) {
            try {
                Socket clientSocket = serverSocket.accept();
                System.out.println("[SERVER] New client connected: " + clientSocket.getInetAddress());
                for (Player player : players.values()) {
                    System.out.println(player.toString());
                }

                // Handle each client in a separate thread
                Thread clientThread = new Thread(new ClientHandler(clientSocket, nextPlayerId));
                clientThread.setName("Player-" + (nextPlayerId++));
                clientThread.start();
            } catch (IOException e) {
                System.err.println("[SERVER] Error accepting client: " + e.getMessage());
            }
        }
    }

    // Game logic methods - synchronized for thread safety

    // ROOM
    public static synchronized Room createRoom(String roomName, Player host) throws IllegalArgumentException {
        if (host == null) {
            throw new IllegalArgumentException("Host player cannot be null");
        }
        if (roomName == null || roomName.trim().isEmpty()) {
            throw new IllegalArgumentException("Room name cannot be empty");
        }
        if (host.getStatus() != Player.PlayerState.LOBY) {
            throw new IllegalArgumentException("Player is already in a room");
        }
        
        Room room = new Room(nextRoomId++, roomName, host);
        rooms.put(room.getId(), room);
        host.setRoomId(room.getId());
        host.setStatus(Player.PlayerState.ACTIVE);
        System.out.println("[GAME] Room created: " + roomName + " (ID: " + room.getId() + ") by " + host.getName());
        return room;
    }

    public static synchronized Room startRoom(int roomId) throws IllegalStateException {
        Room room = rooms.get(roomId);
        if (room == null) {
            throw new IllegalStateException("Room not found");
        }
        if (room.getState() != Room.RoomState.WAITING) {
            throw new IllegalStateException("Room is already in progress");
        }
        if (room.getPlayers().isEmpty()) {
            throw new IllegalStateException("Cannot start room with no players");
        }
        
        room.setState(Room.RoomState.IN_GAME);
        System.out.println("[GAME] Room " + room.getName() + " started! Players: " + room.getPlayers().size());
        return room;
    }

    public static Room getRoom(int roomId) {
        return rooms.get(roomId);
    }

    public static HashMap<Integer, Room> getRooms() {
        return rooms;
    }

    // PLAYER

    public static synchronized void joinRoom(int roomId, Player player) throws IllegalStateException {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        if (player.getStatus() == Player.PlayerState.ACTIVE) {
            throw new IllegalStateException("Player is already in a room");
        }
        
        Room room = rooms.get(roomId);
        if (room == null) {
            throw new IllegalStateException("Room not found");
        }
        if (room.getState() != Room.RoomState.WAITING) {
            throw new IllegalStateException("Room is already in progress");
        }
        if(room.getPlayers().size() >= 4){
            throw new IllegalStateException("Room is full");
        } 
        
        room.getPlayers().put(player.getId(),player);
        player.setRoomId(roomId);
        player.setStatus(Player.PlayerState.ACTIVE);
        System.out.println("[GAME] " + player.getName() + " joined room: " + room.getName() + " (Players: "
                + room.getPlayers().size() + ")");
    }

    public static synchronized boolean leaveRoom(int roomId, Player player) throws IllegalStateException {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        
        Room room = rooms.get(roomId);
        if (room == null) {
            throw new IllegalStateException("Room not found");
        }
        if (!room.getPlayers().containsKey(player.getId())) {
            throw new IllegalStateException("Player is not in this room");
        }
        
        room.getPlayers().remove(player.getId());
        player.setRoomId(-1);
        player.setStatus(Player.PlayerState.LOBY);
        System.out.println("[GAME] " + player.getName() + " left room: " + room.getName() + " (Players left: "
                + room.getPlayers().size() + ")");
        
        // Remove room if empty and not in game
        if (room.getPlayers().isEmpty() && (room.getState() == Room.RoomState.WAITING || room.getState() == Room.RoomState.FINISHED)) {
            rooms.remove(roomId);
            System.out.println("[GAME] Room " + room.getName() + " removed (empty)");
        }
        
        return true;
    }

    public static synchronized int rollDice(int playerId) throws IllegalStateException {
        Player player = players.get(playerId);
        if (player == null) {
            throw new IllegalStateException("Player not found");
        }
        if (player.getStatus() != Player.PlayerState.ACTIVE) {
            throw new IllegalStateException("Player is not in an active room");
        }
        
        int result = player.rollDice();
        Room room = rooms.get(player.getRoomId());
        room.nexTurn();
        Player currentPlayerinRoom = rooms.get(player.getRoomId()).getPlayers().get(player.getId());
        currentPlayerinRoom.move(result);
        System.out.println("[GAME] " + currentPlayerinRoom + " rolled: " + result);
        return result;
    }

    public static Tile checkTile(int position) throws IllegalArgumentException {
        ArrayList<Tile> tileList = boardTiles.getTiles();
        if (position < 0 || position >= tileList.size()) {
            throw new IllegalArgumentException("Invalid tile position: " + position);
        }
        return tileList.get(position);
    }

    public static synchronized boolean buyTile(int playerId, int tileId) throws IllegalStateException {
        Room room = rooms.get(players.get(playerId).getRoomId());
        if(room == null){
            throw new IllegalStateException("Room not found");
        }
        Player player = room.getPlayers().get(playerId);
        if (player == null) {
            throw new IllegalStateException("Player not found");
        }
        if (player.getStatus() != Player.PlayerState.ACTIVE) {
            throw new IllegalStateException("Player is not in an active room");
        }
        Tile tile = room.getTiles().getTiles().get(tileId);
        if (tile == null) {
            throw new IllegalArgumentException("Tile cannot be null");
        }
        
        boolean success = player.buyTile(tile);
        if (success) {
            System.out.println(
                    "[GAME] " + player.getName() + " bought: " + tile.getName() + " for $" + tile.getPrice());
        }
        return success;
    }

    public static synchronized boolean payRent(int payerId, int ownerId, int amount) throws IllegalStateException {
        Room room = rooms.get(players.get(payerId).getRoomId());
        if(room == null){
            throw new IllegalStateException("Room not found");
        }
        Player payer = room.getPlayers().get(payerId);
        Player owner = room.getPlayers().get(ownerId);
        if (payer == null || owner == null) {
            throw new IllegalStateException("Player not found");
        }
        if (payer.getStatus() != Player.PlayerState.ACTIVE) {
            throw new IllegalStateException("Player is not in an active room");
        }
        
        boolean success = payer.pay(amount);
        if (success) {
            owner.setBalance(owner.getBalance() + amount);
            System.out.println(
                    "[GAME] " + payer.getName() + " paid rent: " + amount + " to " + owner.getName());
        }else{
            room.getPlayers().remove(payerId);
            payer.setRoomId(-1);
            room.getShuffleTurns().remove(Integer.valueOf(payerId));
        }
        return success;
    }

    public static Player getPlayer(int playerId) {
        return players.get(playerId);
    }

    public static synchronized void registerPlayer(int playerId, Player player) throws IllegalArgumentException {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }
        if (players.containsKey(playerId)) {
            throw new IllegalArgumentException("Player ID already exists");
        }
        
        players.put(playerId, player);
        System.out.println("[GAME] Player registered: " + player.getName() + " (ID: " + playerId + ")");
    }

    public static synchronized void disconectPlayer(Player player) {
        if (player == null) {
            System.out.println("[GAME] Cannot disconnect: player is null");
            return;
        }
        
        System.out.println("[GAME] Disconnecting player: " + player);
        
        if(player.getStatus() == Player.PlayerState.ACTIVE && player.getRoomId() != -1){
            Room room = rooms.get(player.getRoomId());
            if(room != null){
                room.getPlayers().remove(player.getId());
                System.out.println("[GAME] Player " + player.getName() + " disconnected from room " + room.getName());
                
                // Remove room if empty
                if (room.getPlayers().isEmpty() && room.getState() == Room.RoomState.WAITING) {
                    rooms.remove(room.getId());
                    System.out.println("[GAME] Room " + room.getName() + " removed (empty after disconnect)");
                }
            }
        }
        
        players.remove(player.getId());
        System.out.println("[GAME] Player " + player.getName() + " removed from server");
    }

    public static Tiles getBoardTiles() {
        return boardTiles;
    }

    public static void broadcastMessage(String message, Player excludePlayer) {
        for(Player player : players.values()){
            if (excludePlayer != null && player.getId() == excludePlayer.getId()) {
                continue;
            }
            System.out.println("[BROADCAST] To " + player.getName() + ": " + message);
            player.sendMessage("EVT|" + message);
        }
    }

}
