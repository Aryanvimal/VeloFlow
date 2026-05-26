# Technical Interview Study Guide: VeloFlow Project

Use this study guide to master the concepts behind VeloFlow before your interview on May 29th. This document breaks down the code, explains the core systems, and outlines mock questions with perfect answers.

---

## 1. Project Architecture Overview

VeloFlow is built on a **clean, modular, zero-framework backend architecture** using Java SE's built-in libraries, paired with a modern Single-Page Application (SPA) frontend.

```mermaid
graph TD
    Browser[Web Browser client] <-->|HTTP Requests| Main[Main.java]
    Main -->|Router| TFH[StaticFileHandler.java]
    Main -->|Router| TH[TaskHandler.java]
    TFH -->|Reads| Resources[src/main/resources/web]
    TH -->|Queries / Mutations| DB[Database.java]
    DB -->|Reads / Writes| JSON[(data/tasks.json)]
    DB <-->|Serializes / Deserializes| Task[Task.java Model]
```

### Components and Files
1. **[Main.java](file:///e:/PROJECT/JAVA/src/main/java/com/veloflow/Main.java)**: Entry point. Instantiates the database, starts the built-in HTTP server on port 8080, registers endpoints (contexts), and assigns a thread pool.
2. **[Task.java](file:///e:/PROJECT/JAVA/src/main/java/com/veloflow/Task.java)**: The data model (POJO - Plain Old Java Object). Represents a Kanban card with standard fields (ID, title, description, status, priority, dueDate).
3. **[Database.java](file:///e:/PROJECT/JAVA/src/main/java/com/veloflow/Database.java)**: Simulates a persistent database. It reads and writes lists of `Task` objects to a local file (`data/tasks.json`) using Google Gson, using thread-safe synchronization.
4. **[StaticFileHandler.java](file:///e:/PROJECT/JAVA/src/main/java/com/veloflow/StaticFileHandler.java)**: Reads frontend web assets (`index.html`, `style.css`, `script.js`) from resources and streams them back to the client with correct headers.
5. **[TaskHandler.java](file:///e:/PROJECT/JAVA/src/main/java/com/veloflow/TaskHandler.java)**: The REST API controller. Maps HTTP request methods (`GET`, `POST`, `PUT`, `DELETE`) to the database actions and handles JSON serialization/deserialization.

---

## 2. Core Java SE Concepts Explained

### A. Concurrency & Thread-Safety
* **Why it matters:** In Java, an `HttpServer` spawns a new thread from its executor pool for *every* incoming web request. If 5 users click "New Task" at the same exact microsecond, 5 different threads will execute the Java code simultaneously.
* **How we solve it:** In [Database.java](file:///e:/PROJECT/JAVA/src/main/java/com/veloflow/Database.java), we declare all CRUD methods (like `saveTasks`, `addTask`, `deleteTask`) as `synchronized`. 
  - **Concept:** When a method is `synchronized`, the executing thread must acquire the object's monitor lock. Only **one thread** can run any synchronized method of that object at a time. Other threads are blocked in a queue until the active thread completes, preventing **race conditions** and data corruption in `tasks.json`.

### B. Java File I/O & Streams
* **Reading (`FileReader`):** We use a character stream to open the JSON file and parse it.
* **Writing (`FileWriter`):** We open the file and overwrite it with the newly serialized list. We wrap this in a **try-with-resources** statement (`try (FileWriter writer = new FileWriter(path)) { ... }`).
  - **Why try-with-resources is clean:** It implements `AutoCloseable`. It guarantees that file writers and readers are closed automatically when the block exits, preventing **memory and resource leaks** (like leaving file descriptors open on the OS).

---

## 3. Web & Network Concepts

### A. REST APIs & HTTP Methods
REST (Representational State Transfer) is an architectural style for designing APIs. We use standard HTTP verbs:
* `GET /api/tasks` — Retrieve the collection of tasks. (Status: `200 OK`)
* `POST /api/tasks` — Create a new task. The JSON payload is in the request body. (Status: `201 Created`)
* `PUT /api/tasks` — Update an existing task's properties (like status or priority). (Status: `200 OK`)
* `DELETE /api/tasks?id={uuid}` — Remove a task. We use query parameters to send the ID. (Status: `200 OK`)

### B. What is CORS (Cross-Origin Resource Sharing)?
Browsers have a security mechanism called **Same-Origin Policy**. If your HTML page runs on `http://localhost:5500` but tries to fetch data from `http://localhost:8080/api/tasks`, the browser blocks it because the ports (origins) don't match.
* **Our Solution:** In [TaskHandler.java](file:///e:/PROJECT/JAVA/src/main/java/com/veloflow/TaskHandler.java), we explicitly attach response headers:
  - `Access-Control-Allow-Origin: *` (Allows any web page to request this api)
  - `Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS` (Permits these CRUD operations)
  - We also handle `OPTIONS` requests. Browsers send a pre-flight `OPTIONS` request before dangerous methods (like DELETE or PUT) to check if the server allows them. We instantly return `204 No Content` for OPTIONS.

---

## 4. Anticipated Interview Questions & Model Answers

### Q1: Why did you choose to build a custom HTTP server instead of using Spring Boot?
> **Answer:** *"I chose to build this project with Java SE's built-in `HttpServer` to demonstrate a strong foundational understanding of networking, sockets, and the HTTP protocol. Spring Boot hides these mechanics behind annotations (like `@RestController`). By writing my own routing controllers (`StaticFileHandler` and `TaskHandler`), configuring multi-threaded executors manually, and managing thread-safety directly, I gained a deeper appreciation for how Java web frameworks function under the hood. It shows I can write clean, high-performance web applications without relying blindly on external frameworks."*

### Q2: How does your application handle concurrent requests? What would happen if multiple users edit tasks at the same time?
> **Answer:** *"In `Main.java`, I configured the server with a thread pool executor (`Executors.newFixedThreadPool(10)`). This allows the server to process up to 10 incoming client connections concurrently. To prevent thread conflict or data corruption when multiple threads write to the same `tasks.json` database file, I made the `Database` methods `synchronized`. This ensures that access to the file is strictly serialized, meaning only one thread can modify the task storage at a single time while other threads wait their turn, maintaining complete data integrity."*

### Q3: What is the benefit of using Maven and Gson in this project?
> **Answer:** *"Maven is used as our project management tool to standardize compilation (`mvn compile`) and run targets (`exec-maven-plugin`). We use Google `Gson` for JSON serialization and deserialization. Without Gson, I would have had to write manual string-parsing algorithms to parse nested brackets and extract JSON fields, which is bug-prone and inefficient. Gson allows me to convert HTTP request payloads directly into structured Java `Task` objects, keeping the code highly maintainable and professional."*

### Q4: How is data stored, and what happens when the application restarts?
> **Answer:** *"Data is stored locally in a `tasks.json` file inside the `data/` folder. The database class reads the file into an in-memory `ArrayList` whenever a GET request is made, and writes back the updated array during POST, PUT, or DELETE. Because it writes to the local disk, data is completely persistent. If the server is stopped, restarted, or if the server machine is rebooted, all board layouts, descriptions, and tasks remain fully preserved."*
