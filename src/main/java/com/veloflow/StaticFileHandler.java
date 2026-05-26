package com.veloflow;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Serves static frontend assets (HTML, CSS, JS) from the resources folder.
 * This class reads files from the classpath (`src/main/resources/web`) 
 * and streams them back to the client with the proper Content-Type headers.
 */
public class StaticFileHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String requestPath = exchange.getRequestURI().getPath();
        
        // Default to index.html if pointing to root /
        if (requestPath.equals("/")) {
            requestPath = "/index.html";
        }

        // Locate file in the resource folder
        String resourcePath = "/web" + requestPath;
        InputStream is = getClass().getResourceAsStream(resourcePath);

        if (is == null) {
            // File not found, respond with 404
            String response = "404 Not Found";
            exchange.sendResponseHeaders(404, response.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes());
            }
            return;
        }

        // Set correct MIME type to prevent browser console errors
        String contentType = getContentType(requestPath);
        exchange.getResponseHeaders().set("Content-Type", contentType);

        // Read resource and write bytes to the response body
        exchange.sendResponseHeaders(200, 0); // 0 means chunked/streaming response
        try (OutputStream os = exchange.getResponseBody();
             InputStream fileStream = is) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = fileStream.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
        }
    }

    /**
     * Determines Content-Type header based on the file extension.
     */
    private String getContentType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=UTF-8";
        if (path.endsWith(".css")) return "text/css; charset=UTF-8";
        if (path.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (path.endsWith(".json")) return "application/json; charset=UTF-8";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }
}
