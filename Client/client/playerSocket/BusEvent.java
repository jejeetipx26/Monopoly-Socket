package client.playerSocket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class BusEvent extends Thread {
    private BufferedReader in;
    private boolean running = true;
    private static final HashMap<String, List<Consumer<String>>> listeners = new HashMap<>();
    private static final HashMap<String, CompletableFuture<String>> requests = new HashMap<>();

    BusEvent(Socket socket) throws IOException {
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
    }

    public void stopRunning() {
        this.running = false;
    }

    public static synchronized void subscribe(String eventType, Consumer<String> handler) {
        listeners.computeIfAbsent(eventType, k -> new ArrayList<>()).add(handler);
    }

    public static synchronized void unsubscribe(String eventType, Consumer<String> handler) {
        List<Consumer<String>> list = listeners.get(eventType);
        if (list != null)
            list.remove(handler);
    }

    public static synchronized void publish(String eventType, String eventData) {
        List<Consumer<String>> eventListeners = listeners.get(eventType);
        if (eventListeners != null) {
            for (Consumer<String> handler : eventListeners) {
                handler.accept(eventData);
            }
        }
    }

    public static CompletableFuture<String> sendRequest(String requestType) {
        CompletableFuture<String> future = new CompletableFuture<>();
        synchronized (requests) {
            requests.put(requestType, future);
        }
        return future;
    }

    @Override
    public void run() {
        String message;
        try {
            while (running &&(message = in.readLine()) != null) {
                System.out.println("Bus Event Received: " + message);
                String[] stringParts = message.split("\\|");

                String packetType = stringParts[0];
                String respType = stringParts[1];
                String data = stringParts.length > 2 ? String.join("|", java.util.Arrays.copyOfRange(stringParts, 2, stringParts.length)) : "";
                if (packetType.equals("EVT")) {
                    BusEvent.publish(respType, data);
                } else {
                    CompletableFuture<String> future = requests.remove(respType);
                    if (future != null) {
                        future.complete(data);
                    }
                }
            }
        } catch (Exception e) {
            e.getStackTrace();
        }

        System.out.println("Bus Event Stopped");
    }
}
