package com.veloflow;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Handles REST API requests under "/api/tasks".
 * Supports GET (fetch all), POST (create task), PUT (update task), and DELETE (remove task).
 * Includes Full CORS headers so it can be called from different origins during testing.
 */
public class TaskHandler implements HttpHandler {
    private final Database db;
    private final Gson gson;

    public TaskHandler(Database db) {
        this.db = db;
        this.gson = new Gson();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        // Add CORS headers to all responses to support web interactions
        setCorsHeaders(exchange);

        String method = exchange.getRequestMethod();

        // Handle pre-flight OPTIONS request (common in browser environments)
        if (method.equalsIgnoreCase("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        try {
            switch (method.toUpperCase()) {
                case "GET":
                    handleGet(exchange);
                    break;
                case "POST":
                    handlePost(exchange);
                    break;
                case "PUT":
                    handlePut(exchange);
                    break;
                case "DELETE":
                    handleDelete(exchange);
                    break;
                default:
                    sendResponse(exchange, 405, "Method Not Allowed");
                    break;
            }
        } catch (Exception e) {
            System.err.println("Error processing request: " + e.getMessage());
            e.printStackTrace();
            sendResponse(exchange, 500, "Internal Server Error: " + e.getMessage());
        }
    }

    /**
     * GET /api/tasks -> Returns all tasks in JSON format.
     */
    private void handleGet(HttpExchange exchange) throws IOException {
        List<Task> tasks = db.getAllTasks();
        String jsonResponse = gson.toJson(tasks);
        sendJsonResponse(exchange, 200, jsonResponse);
    }

    /**
     * POST /api/tasks -> Reads JSON payload, creates a new Task, and returns the created Task.
     */
    private void handlePost(HttpExchange exchange) throws IOException {
        String body = readRequestBody(exchange);
        Task newTask = gson.fromJson(body, Task.class);
        
        if (newTask.getTitle() == null || newTask.getTitle().trim().isEmpty()) {
            sendResponse(exchange, 400, "Task title is required");
            return;
        }

        db.addTask(newTask);
        String jsonResponse = gson.toJson(newTask);
        sendJsonResponse(exchange, 201, jsonResponse);
    }

    /**
     * PUT /api/tasks -> Reads JSON payload and updates an existing task.
     */
    private void handlePut(HttpExchange exchange) throws IOException {
        String body = readRequestBody(exchange);
        Task updatedTask = gson.fromJson(body, Task.class);

        if (updatedTask.getId() == null || updatedTask.getId().trim().isEmpty()) {
            sendResponse(exchange, 400, "Task ID is required for updates");
            return;
        }

        boolean updated = db.updateTask(updatedTask);
        if (updated) {
            String jsonResponse = gson.toJson(updatedTask);
            sendJsonResponse(exchange, 200, jsonResponse);
        } else {
            sendResponse(exchange, 404, "Task not found with ID: " + updatedTask.getId());
        }
    }

    /**
     * DELETE /api/tasks?id={id} -> Deletes a task by ID query parameter.
     */
    private void handleDelete(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        String id = null;

        // Extract "id" from query parameter (e.g., id=xyz)
        if (query != null) {
            String[] params = query.split("&");
            for (String param : params) {
                String[] pair = param.split("=");
                if (pair.length == 2 && pair[0].equalsIgnoreCase("id")) {
                    id = pair[1];
                    break;
                }
            }
        }

        if (id == null || id.trim().isEmpty()) {
            sendResponse(exchange, 400, "Query parameter 'id' is required");
            return;
        }

        boolean deleted = db.deleteTask(id);
        if (deleted) {
            sendResponse(exchange, 200, "Task successfully deleted");
        } else {
            sendResponse(exchange, 404, "Task not found with ID: " + id);
        }
    }

    // --- Helper Methods ---

    private void setCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private String readRequestBody(HttpExchange exchange) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private void sendResponse(HttpExchange exchange, int statusCode, String responseText) throws IOException {
        byte[] bytes = responseText.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
