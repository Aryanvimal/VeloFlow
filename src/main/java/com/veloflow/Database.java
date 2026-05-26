package com.veloflow;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Handles JSON file-based storage for Tasks.
 * This class simulates a database by saving lists of tasks to a local file.
 * All methods are synchronized to ensure thread-safety since the web server 
 * is multi-threaded and multiple users/requests could access the file simultaneously.
 */
public class Database {
    private static final String FILE_PATH = "data/tasks.json";
    private final Gson gson;

    public Database() {
        // Pretty printing makes the json file human-readable in the IDE
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        initDatabase();
    }

    /**
     * Initializes the data directory and tasks.json file.
     * Seeds default tasks if the file is new or empty.
     */
    private void initDatabase() {
        try {
            File file = new File(FILE_PATH);
            File parentDir = file.getParentFile();
            
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs();
            }

            if (!file.exists() || file.length() == 0) {
                file.createNewFile();
                // Seed with mock data so the app looks complete at launch
                List<Task> defaultTasks = new ArrayList<>();
                defaultTasks.add(new Task(
                        UUID.randomUUID().toString(),
                        "Understand JDK HttpServer Routing",
                        "Review how Main, TaskHandler, and StaticFileHandler map client requests to server handlers.",
                        "IN_PROGRESS",
                        "HIGH",
                        "2026-05-28"
                ));
                defaultTasks.add(new Task(
                        UUID.randomUUID().toString(),
                        "Set up Project Environment",
                        "Created Maven project structure and verified Maven dependency compilation with Gson.",
                        "DONE",
                        "MEDIUM",
                        "2026-05-26"
                ));
                defaultTasks.add(new Task(
                        UUID.randomUUID().toString(),
                        "Ace Java Interview Questions",
                        "Review the study guide on core Java concepts, thread-safety, standard streams, and REST APIs.",
                        "TODO",
                        "HIGH",
                        "2026-05-29"
                ));
                saveTasks(defaultTasks);
            }
        } catch (IOException e) {
            System.err.println("Error initializing database file: " + e.getMessage());
        }
    }

    /**
     * Reads all tasks from the JSON file.
     */
    public synchronized List<Task> getAllTasks() {
        File file = new File(FILE_PATH);
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }

        try (FileReader reader = new FileReader(file)) {
            Type listType = new TypeToken<ArrayList<Task>>() {}.getType();
            List<Task> tasks = gson.fromJson(reader, listType);
            return tasks != null ? tasks : new ArrayList<>();
        } catch (IOException e) {
            System.err.println("Error reading from database: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Saves the full list of tasks back to the JSON file.
     */
    public synchronized void saveTasks(List<Task> tasks) {
        try (FileWriter writer = new FileWriter(FILE_PATH)) {
            gson.toJson(tasks, writer);
        } catch (IOException e) {
            System.err.println("Error writing to database: " + e.getMessage());
        }
    }

    /**
     * Adds a single task. Generates an ID if not present.
     */
    public synchronized void addTask(Task task) {
        if (task.getId() == null || task.getId().trim().isEmpty()) {
            task.setId(UUID.randomUUID().toString());
        }
        if (task.getCreatedAt() == 0) {
            task.setCreatedAt(System.currentTimeMillis());
        }
        List<Task> tasks = getAllTasks();
        tasks.add(task);
        saveTasks(tasks);
    }

    /**
     * Updates an existing task. Returns true if task was found and updated.
     */
    public synchronized boolean updateTask(Task updatedTask) {
        List<Task> tasks = getAllTasks();
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId().equals(updatedTask.getId())) {
                // Keep the original creation date if the updated task has it blank
                if (updatedTask.getCreatedAt() == 0) {
                    updatedTask.setCreatedAt(tasks.get(i).getCreatedAt());
                }
                tasks.set(i, updatedTask);
                saveTasks(tasks);
                return true;
            }
        }
        return false;
    }

    /**
     * Deletes a task by ID. Returns true if task was deleted.
     */
    public synchronized boolean deleteTask(String id) {
        List<Task> tasks = getAllTasks();
        boolean removed = tasks.removeIf(task -> task.getId().equals(id));
        if (removed) {
            saveTasks(tasks);
        }
        return removed;
    }
}
