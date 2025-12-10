package server.model;

import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;

public class Player {

    public enum PlayerColor {
        GREEN,
        BLUE,
        RED,
        YELLOW
    }

    public enum PlayerState {
        LOBY,
        ACTIVE,
        BANKRUPT
    }

    public enum PlayerType {
        RM,
        NORMAL
    }

    private int id;
    private int roomId = -1;
    private String name;
    private ArrayList<Tile> asset;
    private PlayerColor color;
    private short position;
    private PlayerType type;
    private PlayerState status;
    private int balance;
    private Socket socket;

    public Player(int id, String name, PlayerType type, Socket socket) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.asset = new ArrayList<>();
        this.position = 0;
        this.status = PlayerState.LOBY;
        this.balance = 1500;
        this.socket = socket;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ArrayList<Tile> getAsset() {
        return asset;
    }

    public void setAsset(ArrayList<Tile> asset) {
        this.asset = asset;
    }

    public PlayerColor getColor() {
        return color;
    }

    public void setColor(PlayerColor color) {
        this.color = color;
    }

    public int getRoomId() {
        return roomId;
    }

    public void setRoomId(int roomId) {
        this.roomId = roomId;
    }

    public short getPosition() {
        return position;
    }

    public void setPosition(short position) {
        this.position = position;
    }

    public PlayerType getType() {
        return type;
    }

    public void setType(PlayerType type) {
        this.type = type;
    }

    public PlayerState getStatus() {
        return status;
    }

    public void setStatus(PlayerState status) {
        this.status = status;
    }

    public int getBalance() {
        return balance;
    }

    public void setBalance(int balance) {
        this.balance = balance;
    }

    public Socket getSocket() {
        return socket;
    }

    @Override
    public String toString() {
        return "Player{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", asset=" + asset +
                ", color=" + color +
                ", position=" + position +
                ", type=" + type +
                ", status=" + status +
                ", balance=" + balance +
                '}';
    }


    // Actions

    public void sendMessage(String message){
        try {
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            out.println(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void move(int steps) {
        this.position = (short) ((this.position + steps) % 40);
    }

    public boolean buyTile(Tile tile) {
        if (tile == null || tile.getPrice() <= 0) {
            return false;
        }
        if (this.balance >= tile.getPrice()) {
            this.balance -= tile.getPrice();
            this.asset.add(tile);
            return true;
        }
        return false;
    }

    public boolean pay(int amount) {
        if (amount <= 0) {
            return false;
        }
        if (this.balance >= amount) {
            this.balance -= amount;
            return true;
        }
        return false;
    } // ini jg

    public int rollDice() {
        int dice1 = (int) (Math.random() * 6) + 1;
        int dice2 = (int) (Math.random() * 6) + 1;
        return dice1 + dice2;
    } // ini jg
}
