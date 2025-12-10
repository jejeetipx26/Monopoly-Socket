package client.model;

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
    private HashMap<Integer ,Player> players;
    private RoomState state;

    public Room(int id, String name, Player host) {
        this.id = id;
        this.name = name;
        this.host = host;
        this.players = new HashMap<>();
        this.players.put(host.getId() ,host);
        this.state = RoomState.WAITING;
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

    public HashMap<Integer ,Player> getPlayers() {
        return players;
    }

    public RoomState getState() {
        return state;
    }

    public void setState(RoomState state) {
        this.state = state;
    }

    @Override
    public String toString() {
        return "Room{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", host=" + host +
                ", players=" + players +
                ", state=" + state +
                '}';
    }
}
