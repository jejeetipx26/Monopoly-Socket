package server.model;

import java.util.ArrayList;
import java.util.HashMap;

public class Room {

    public enum RoomState {
        WAITING,
        IN_GAME,
        FINISHED
    }

    private int id;
    private String name;
    private Player host;
    private int totalTurns;
    private ArrayList<Integer> shuffleTurns;
    private HashMap<Integer,Player> players;
    private RoomState state;
    private Tiles tiles;

    public Room(int id, String name, Player host) {
        this.id = id;
        this.name = name;
        this.host = host;
        this.players = new HashMap<>();
        this.players.put(host.getId(),host);
        this.state = RoomState.WAITING;
        this.tiles = new Tiles();
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Player getHost() {
        return host;
    }

    public HashMap<Integer,Player> getPlayers() {
        return players;
    }

    public RoomState getState() {
        return state;
    }

    public void setState(RoomState state) {
        this.state = state;
    }

    public Tiles getTiles() {
        return tiles;
    }

    public int getTotalTurns() {
        return totalTurns;
    }
    public void nexTurn() {
        this.totalTurns++;
    }
    
    public int getCurrenTurn(){
        return this.shuffleTurns.get(this.totalTurns % this.shuffleTurns.size());   
    }

    public ArrayList<Integer> getShuffleTurns() {
        return shuffleTurns;
    }

    public void setShuffleTurns() {
        this.shuffleTurns = new ArrayList<>();
        for(Player p : players.values()){
            this.shuffleTurns.add(p.getId());
        }
    }
}