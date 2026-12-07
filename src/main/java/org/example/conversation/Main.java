package org.example.conversation;

import com.sun.net.httpserver.HttpServer;


import java.net.InetSocketAddress;
import java.time.Duration;

public final class Main {
    private static final String HOST = "127.0.0.1";

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        int wsPort = Integer.parseInt(System.getenv().getOrDefault("WS_PORT", "8081"));
        int httpPort = Integer.parseInt(System.getenv().getOrDefault("HTTP_PORT", "8082"));
        String path = System.getenv().getOrDefault("WS_PATH", JsonWebSocketServer.DEFAULT_PATH);
        JsonWebSocketServer server = new JsonWebSocketServer(
                new InetSocketAddress(HOST, wsPort), path,
                new PriorityClientMessageHandler(new DemoAuthenticator()));

        
        HttpServer http = ExampleHttpEndpoint.create(new InetSocketAddress(HOST, httpPort));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            http.stop(0);
            try {
                server.stop(1000);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        }, "server-shutdown"));
        try {
            server.start();
            int listeningPort = server.awaitListening(Duration.ofSeconds(10));
            http.start();
            System.out.printf("Listening at ws://%s:%d%s%n", HOST, listeningPort, path);
            System.out.printf("HTTP endpoint at http://%s:%d%s%n", HOST, http.getAddress().getPort(),
                    ExampleHttpEndpoint.PATH);
        } catch (Exception startupFailure) {
            http.stop(0);
            server.stop(1000);
            throw startupFailure;
        }
    }
}