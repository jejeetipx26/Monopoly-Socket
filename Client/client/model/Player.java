package client.model;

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
    private int roomId;
    private String name;
    private ArrayList<Tile> asset;
    private PlayerColor color;
    private short position;
    private PlayerType type;
    private PlayerState status;
    private int balance;

    public Player(int id, String name, PlayerType type) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.asset = new ArrayList<>();
        this.position = 0;
        this.status = PlayerState.LOBY;
        this.balance = 1500;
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

    public void addAsset(Tile asset) {
        this.asset.add(asset);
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
}
