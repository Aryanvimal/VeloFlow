package com.veloflow;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * Entry point for VeloFlow HTTP Server.
 * Sets up and boots Java's built-in HttpServer, creates contexts for routing,
 * and configures a multi-threaded executor to handle requests concurrently.
 */
public class Main {
    private static final int PORT = 8080;
    private static final int THREAD_POOL_SIZE = 10;

    public static void main(String[] args) {
        try {
            // 1. Initialize the simulated JSON database
            Database db = new Database();
            System.out.println("[INFO] Simulated database initialized (data/tasks.json).");

            // 2. Create the HttpServer on port 8080 with a backlog of 0 (uses system default)
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

            // 3. Register HTTP Contexts (routes)
            // Anything hitting /api/tasks is handled by TaskHandler (REST API)
            server.createContext("/api/tasks", new TaskHandler(db));
            
            // Everything else is routed to StaticFileHandler to serve HTML/CSS/JS files
            server.createContext("/", new StaticFileHandler());

            // 4. Configure Thread Executor
            // Assign a thread pool so the server handles concurrent client requests in parallel
            // instead of processing them sequentially on the main thread.
            server.setExecutor(Executors.newFixedThreadPool(THREAD_POOL_SIZE));

            // 5. Start Server
            server.start();
            
            System.out.println("==================================================");
            System.out.println("      VELOFLOW SERVER RUNNING SUCCESSFULLY!       ");
            System.out.println("==================================================");
            System.out.println(" -> Local Dashboard: http://localhost:" + PORT + "/");
            System.out.println(" -> API Endpoint:    http://localhost:" + PORT + "/api/tasks");
            System.out.println(" -> Thread Pool:     Active (" + THREAD_POOL_SIZE + " threads)");
            System.out.println(" Press Ctrl+C to terminate the application.");
            System.out.println("==================================================");

        } catch (IOException e) {
            System.err.println("[ERROR] Failed to start HTTP server: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
