package server;

import java.io.*;
import java.net.*;

import server.model.*;
import server.model.Player.PlayerType;

public class ClientHandler implements Runnable {
    private Socket socket;
    private int playerId;
    private Player player;
    private PrintWriter out;
    private BufferedReader in;
    private boolean disconnected = false;

    public ClientHandler(Socket socket, int playerId) {
        this.socket = socket;
        this.playerId = playerId;
    }

    @Override
    public void run() {
        try {
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            System.out.println("[" + Thread.currentThread().getName() + "] Connected");

            String request;
            while ((request = in.readLine()) != null && !request.isEmpty()) {
                System.out.println("[" + Thread.currentThread().getName() + "] Request: " + request);
                handleRequest(request);
            }

        } catch (IOException e) {
            System.out.println("[" + Thread.currentThread().getName() + "] Disconnected");
            handleDisconnect();
        } finally {
            try {
                socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void handleRequest(String request) {
        String[] parts = request.split("\\|");
        String action = parts[0];

        try {
            switch (action) {
                case "DISCONNECT":
                    handleDisconnect();
                    break;
                case "CREATE_PLAYER":
                    handleCreatePlayer(parts);
                    break;
                case "CREATE_ROOM":
                    handleCreateRoom(parts);
                    break;
                case "JOIN_ROOM":
                    handleJoinRoom(parts);
                    break;
                case "LEAVE_ROOM":
                    handleLeavingRoom();
                    break;
                case "LEAVE_GAME":
                    handleLeaveGame(parts);
                    break;
                case "START_ROOM":
                    handleStartRoom(parts);
                    break;
                case "ROLL_DICE":
                    handleRollDice();
                    break;
                case "NEXT_TURN":
                    handleNextTurn(parts);
                    break;
                case "LIST_ROOMS":
                    handleListRooms();
                    break;
                case "PAY_RENT":
                    handlePayRent(parts);
                    break;
                case "BUY_TILE":
                    handleBuyTile(parts);
                    break;
                default:
                    out.println("ERROR:Unknown action: " + action);
            }
        } catch (Exception e) {
            System.err.println("[" + Thread.currentThread().getName() + "] Error: " + e.getMessage());
            out.println("ERROR:" + e.getMessage());
        }
    }

    // Done
    private void handleCreatePlayer(String[] parts) {
        try {
            // CREATE_PLAYER|playerName|type
            if (parts.length < 3) {
                out.println("ERROR|Invalid parameters - expected 3 parts");
                return;
            }
            String name = parts[1];
            if (name == null || name.trim().isEmpty()) {
                out.println("ERROR|Player name cannot be empty");
                return;
            }
            Player.PlayerType type = Player.PlayerType.valueOf(parts[2].toUpperCase());

            player = new Player(playerId, name, type, socket);
            Server.registerPlayer(playerId, player);
            out.println("RESP|PLAYER_ID|" + playerId);
        } catch (IllegalArgumentException e) {
            out.println("ERROR|" + e.getMessage());
            System.err.println("[" + Thread.currentThread().getName() + "] Error creating player: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR|Failed to create player");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Done
    private void handleDisconnect() {
        if (disconnected)
            return;
        disconnected = true;

        Server.disconectPlayer(player);

        out.println("RESP|DISCONNECTED");
        try {
            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Done
    private void handleCreateRoom(String[] parts) {
        try {
            // CREATE_ROOM|roomName
            if (player == null) {
                out.println("ERROR|Player not created");
                return;
            }
            if (parts.length < 2) {
                out.println("ERROR|Invalid parameters - expected 2 parts");
                return;
            }
            String roomName = parts[1];
            player.setType(PlayerType.RM);
            Room room = Server.createRoom(roomName, player);
            out.println("RESP|ROOM_CREATED|" + room.getId() + "|" + roomName + "|" + room.getPlayers().size());
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println("ERROR|" + e.getMessage());
            System.err.println("[" + Thread.currentThread().getName() + "] Error creating room: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR|Failed to create room");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Done
    private void handleListRooms() {
        // LIST_ROOMS
        java.util.HashMap<Integer, Room> rooms = Server.getRooms();
        if (rooms.isEmpty()) {
            out.println("RESP|ROOMS_LIST|EMPTY");
        } else {
            StringBuilder sb = new StringBuilder("RESP|ROOMS_LIST|");
            for (Room room : rooms.values()) {
                if (room.getState() != Room.RoomState.WAITING)
                    continue;
                sb.append(room.getId()).append(",").append(room.getName()).append(",").append(room.getHost().getId())
                        .append(",").append(room.getHost().getName())
                        .append(",").append(room.getPlayers().size())
                        .append("|");
            }
            out.println(sb.toString());
        }
    }

    // Done
    private void handleLeavingRoom() {
        try {
            // LEAVE_ROOM|roomId
            if (player == null) {
                out.println("ERROR|Player not created");
                return;
            }
            if (player.getRoomId() == -1) {
                out.println("ERROR|Player is not in a room");
                return;
            }

            int roomId = player.getRoomId();
            Server.leaveRoom(roomId, player);
            out.println("RESP|LEFT_ROOM|" + roomId);
            Server.broadcastMessage("LEAVE_ROOM|" + playerId, player);
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println("ERROR|" + e.getMessage());
            System.err.println("[" + Thread.currentThread().getName() + "] Error leaving room: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR|Failed to leave room");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // DONE
    private void handleJoinRoom(String[] parts) {
        try {
            // JOIN_ROOM|roomId
            if (player == null) {
                out.println("ERROR|Player not created");
                return;
            }
            if (parts.length < 2) {
                out.println("ERROR|Invalid parameters - expected 2 parts");
                return;
            }

            int roomId = Integer.parseInt(parts[1]);
            Server.joinRoom(roomId, player);
            StringBuilder sb = new StringBuilder("RESP|JOIN_ROOM|");
            sb.append(player.getId()).append(",").append(player.getName()).append("|");

            out.println(sb.toString());
            Server.broadcastMessage("JOIN_ROOM|" + player.getId() + "," + player.getName(),
                    player);
        } catch (NumberFormatException e) {
            out.println("ERROR|Invalid room ID format");
            System.err.println("[" + Thread.currentThread().getName() + "] Invalid room ID: " + e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println("ERROR|" + e.getMessage());
            System.err.println("[" + Thread.currentThread().getName() + "] Error joining room: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR|Failed to join room");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Done
    private void handleStartRoom(String[] parts) {
        try {
            // START_ROOM|roomId
            if (parts.length < 2) {
                out.println("ERROR|Invalid parameters - expected 2 parts");
                return;
            }

            int roomId = Integer.parseInt(parts[1]);
            Room room = Server.startRoom(roomId);
            room.setShuffleTurns();
            StringBuilder sb = new StringBuilder("ROOM_STARTED|");
            sb.append(roomId).append(",").append(room.getName()).append(",").append(room.getCurrenTurn()).append("|");
            byte i = 0;
            for (Player p : room.getPlayers().values()) {
                byte color = i++;
                sb.append(p.getId()).append(",").append(p.getName()).append(",")
                        .append(Player.PlayerColor.values()[color])
                        .append("|");
            }
            Server.broadcastMessage(sb.toString(), null);
        } catch (NumberFormatException e) {
            out.println("ERROR|Invalid room ID format");
            System.err.println("[" + Thread.currentThread().getName() + "] Invalid room ID: " + e.getMessage());
        } catch (IllegalStateException e) {
            out.println("ERROR|" + e.getMessage());
            System.err.println("[" + Thread.currentThread().getName() + "] Error starting room: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR|Failed to start room");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // DONE
    private void handleRollDice() {
        try {
            // ROLL_DICE|playerId
            if (player == null) {
                out.println("ERROR|Player not created");
                return;
            }

            int result = Server.rollDice(playerId);
            Server.broadcastMessage("DICE_RESULT|" + playerId + "," + result + "," + player.getPosition(), null);
        } catch (IllegalStateException e) {
            out.println("ERROR|" + e.getMessage());
            System.err.println("[" + Thread.currentThread().getName() + "] Error rolling dice: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR|Failed to roll dice");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // DONE
    private void handleNextTurn(String[] parts) {
        try {
            // NEXT_TURN
            if (player == null) {
                out.println("ERROR|Player not created");
                return;
            }
            Room room = Server.getRooms().get(player.getRoomId());
            Server.broadcastMessage("TURN|" + room.getCurrenTurn(), null);
        } catch (NumberFormatException e) {
            out.println("ERROR|Invalid number format in turn data");
            System.err.println("[" + Thread.currentThread().getName() + "] Invalid number format: " + e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println("ERROR|" + e.getMessage());
            System.err.println(
                    "[" + Thread.currentThread().getName() + "] Error processing next turn: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR|Failed to process next turn");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Done
    private void handleBuyTile(String[] parts) {
        try {
            // BUY_TILE|playerId|tileId
            if (player == null) {
                out.println("ERROR|Player not created");
                return;
            }
            if (parts.length < 2) {
                out.println("ERROR|Invalid parameters - expected 2 parts");
                return;
            }

            int playerId = Integer.parseInt(parts[1]);
            int tileId = Integer.parseInt(parts[2]) - 1;

            boolean result = Server.buyTile(playerId, tileId);
            Player p = Server.getRooms().get(player.getRoomId()).getPlayers().get(playerId);
            if (result) {
                Server.broadcastMessage("TILE_BOUGHT|" + p.getId() + "," + tileId + "," + p.getBalance(), null);
            } else {
                out.println("RESP|TILE_BOUGHT|FAIL");
            }
        } catch (NumberFormatException e) {
            out.println("ERROR|Invalid number format in tile data");
            System.err.println("[" + Thread.currentThread().getName() + "] Invalid number format: " + e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println("ERROR|" + e.getMessage());
            System.err.println("[" + Thread.currentThread().getName() + "] Error buying tile: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR|Failed to buy tile");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Done
    private void handlePayRent(String[] parts) {
        try {
            // PAY_RENT|payerId|ownerId|amount
            if (parts.length < 4) {
                out.println("ERROR|Invalid parameters - expected 4 parts");
                return;
            }

            int payerId = Integer.parseInt(parts[1]);
            int ownerId = Integer.parseInt(parts[2]);
            int amount = Integer.parseInt(parts[3]);

            boolean success = Server.payRent(payerId, ownerId, amount);
            if (success) {
                Server.broadcastMessage("RENT_PAID|" + payerId + "|" + ownerId + "|" + amount, null);
            } else {
                Server.broadcastMessage("BANKRUPT|" + payerId, null);
            }
        } catch (NumberFormatException e) {
            out.println("ERROR:Invalid number format in rent data");
            System.err.println("[" + Thread.currentThread().getName() + "] Invalid number format: " + e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println("ERROR:" + e.getMessage());
            System.err.println("[" + Thread.currentThread().getName() + "] Error paying rent: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR:Failed to pay rent");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleLeaveGame(String[] parts) {
        try {
            // LEAVE_GAME|playerId|roomId
            int playerId = Integer.parseInt(parts[1]);
            int roomId = Integer.parseInt(parts[2]);
            Room room = Server.getRooms().get(roomId);
            Player player = room.getPlayers().get(playerId);
            if (player == null) {
                out.println("ERROR|Player not created");
                return;
            }

            Server.leaveRoom(player.getRoomId(), player);
            if(Server.getRoom(roomId) != null){
                room.getShuffleTurns().remove(Integer.valueOf(playerId));
            }
            out.println("RESP|LEAVE_GAME|" + roomId);
            Server.broadcastMessage("LEAVE_GAME|" + playerId, player);
            System.out.println(Server.getRoom(roomId));
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println("ERROR|" + e.getMessage());
            System.err.println("[" + Thread.currentThread().getName() + "] Error leaving room: " + e.getMessage());
        } catch (Exception e) {
            out.println("ERROR|Failed to leave game");
            System.err.println("[" + Thread.currentThread().getName() + "] Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

}
