package client.model;

public class Tile {
    private int id;
    private String name;
    private int price;
    private int rent;
    private String type;
    private boolean isOwned = false;
    private int ownerId;

    public Tile(int id, String name, int price) {
        this(id, name, price, 0, "");
    }

    public Tile(int id, String name, int price, int rent, String type) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.rent = rent;
        this.type = type;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public int getPrice() { return price; }
    public int getRent() { return rent; }
    public String getType() { return type; }
    public boolean isOwned() { return isOwned; }
    public void setOwned(boolean owned) { isOwned = owned; }
    public int getOwnerId() { return ownerId; }
    public void setOwnerId(int ownerId) { this.ownerId = ownerId; }

    @Override
    public String toString() {
        return "Tile{" +
                "id=" + id +
                ", type='" + type + '\'' +
                ", name='" + name + '\'' +
                ", price=" + price +
                ", rent=" + rent +
                '}';
    }
}