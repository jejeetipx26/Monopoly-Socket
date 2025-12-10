package server;
public class Main {
    public static void main(String[] args) {
        try {
            System.out.println("=== Monopoly Game Server ===");
            System.out.println("Starting server...\n");
            Server.start();
        } catch (Exception e) {
            System.err.println("Server failed to start: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

