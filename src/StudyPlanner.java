
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class StudyPlanner {

    static final Path WEB = Path.of("src", "web").toAbsolutePath().normalize();
    static final Path DATA = Path.of("studybloom-data.txt");

    static final List<Task> tasks = new ArrayList<>();
    static final List<Exam> exams = new ArrayList<>();

    static long nextTaskId = 1;
    static long nextExamId = 1;

    static class Task {
        long id;
        String text;
        boolean completed;
        String priority;

        Task(long id, String text, boolean completed, String priority) {
            this.id = id;
            this.text = text;
            this.completed = completed;
            this.priority = priority;
        }
    }

    static class Exam {
        long id;
        String title;
        String date;

        Exam(long id, String title, String date) {
            this.id = id;
            this.title = title;
            this.date = date;
        }
    }

    public static void main(String[] args) throws Exception {

        loadData();

        int port = Integer.parseInt(
            System.getenv().getOrDefault("PORT", "8080")
        );

        HttpServer server = HttpServer.create(
            new InetSocketAddress("0.0.0.0", port), 0
        );

        server.createContext("/", StudyPlanner::handleRequest);

        server.start();

        System.out.println("StudyBloom server started on port: " + port);
        System.out.println("Press Ctrl + C to stop the server.");
    }

    static void handleRequest(HttpExchange exchange) throws IOException {

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        try {

            // Get all tasks
            if (path.equals("/api/tasks") && method.equals("GET")) {
                send(exchange, 200, tasksToJson());
                return;
            }

            // Get all exams
            if (path.equals("/api/exams") && method.equals("GET")) {
                send(exchange, 200, examsToJson());
                return;
            }

            // Add a new task
            if (path.equals("/api/tasks") && method.equals("POST")) {

                Map<String, String> form = readForm(exchange);

                String text = form.getOrDefault("text", "").trim();
                String priority = form.getOrDefault("priority", "Medium").trim();

                if (!priority.equals("High") &&
                    !priority.equals("Medium") &&
                    !priority.equals("Low")) {
                    priority = "Medium";
                }

                if (!text.isEmpty()) {
                    tasks.add(new Task(nextTaskId++, text, false, priority));
                    saveData();
                }

                send(exchange, 200, tasksToJson());
                return;
            }

            // Add a new exam
            if (path.equals("/api/exams") && method.equals("POST")) {

                Map<String, String> form = readForm(exchange);

                String title = form.getOrDefault("title", "").trim();
                String date = form.getOrDefault("date", "").trim();

                if (!title.isEmpty() && !date.isEmpty()) {
                    exams.add(new Exam(nextExamId++, title, date));
                    saveData();
                }

                send(exchange, 200, examsToJson());
                return;
            }

            // Mark task as completed or incomplete
            if (path.equals("/api/tasks/toggle") && method.equals("POST")) {

                Map<String, String> form = readForm(exchange);

                long id = Long.parseLong(
                    form.getOrDefault("id", "0")
                );

                boolean completed = Boolean.parseBoolean(
                    form.getOrDefault("completed", "false")
                );

                for (Task task : tasks) {
                    if (task.id == id) {
                        task.completed = completed;
                        break;
                    }
                }

                saveData();
                send(exchange, 200, tasksToJson());
                return;
            }

            // Display website files
            serveWebsite(exchange);

        } catch (Exception e) {

            e.printStackTrace();

            send(exchange, 500, "{\"error\":\"Server error\"}");
        }
    }

    static Map<String, String> readForm(HttpExchange exchange)
            throws IOException {

        String body = new String(
            exchange.getRequestBody().readAllBytes(),
            StandardCharsets.UTF_8
        );

        Map<String, String> result = new HashMap<>();

        for (String part : body.split("&")) {

            String[] pair = part.split("=", 2);

            if (pair.length == 2) {

                String key = URLDecoder.decode(
                    pair[0], StandardCharsets.UTF_8
                );

                String value = URLDecoder.decode(
                    pair[1], StandardCharsets.UTF_8
                );

                result.put(key, value);
            }
        }

        return result;
    }

    static String tasksToJson() {

        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < tasks.size(); i++) {

            Task t = tasks.get(i);

            if (i > 0) {
                json.append(",");
            }

            json.append("{")
                .append("\"id\":").append(t.id).append(",")
                .append("\"text\":\"").append(escape(t.text)).append("\",")
                .append("\"completed\":").append(t.completed).append(",")
                .append("\"priority\":\"").append(escape(t.priority)).append("\"")
                .append("}");
        }

        return json.append("]").toString();
    }

    static String examsToJson() {

        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < exams.size(); i++) {

            Exam e = exams.get(i);

            if (i > 0) {
                json.append(",");
            }

            json.append("{")
                .append("\"id\":").append(e.id).append(",")
                .append("\"title\":\"").append(escape(e.title)).append("\",")
                .append("\"date\":\"").append(escape(e.date)).append("\"")
                .append("}");
        }

        return json.append("]").toString();
    }

    static String escape(String value) {

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "");
    }

    static void saveData() throws IOException {

        List<String> lines = new ArrayList<>();

        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();

        // Save tasks
        for (Task t : tasks) {

            String encoded = encoder.encodeToString(
                t.text.getBytes(StandardCharsets.UTF_8)
            );

            lines.add(
                "T|" + t.id + "|" + t.completed + "|" +
                t.priority + "|" + encoded
            );
        }

        // Save exams
        for (Exam e : exams) {

            String title = encoder.encodeToString(
                e.title.getBytes(StandardCharsets.UTF_8)
            );

            lines.add("E|" + e.id + "|" + title + "|" + e.date);
        }

        Files.write(DATA, lines, StandardCharsets.UTF_8);
    }

    static void loadData() throws IOException {

        if (!Files.exists(DATA)) {
            return;
        }

        Base64.Decoder decoder = Base64.getUrlDecoder();

        for (String line : Files.readAllLines(DATA)) {

            try {

                String[] parts = line.split("\\|", -1);

                // Load tasks (supports old and new formats)
                if (parts[0].equals("T") &&
                    (parts.length == 4 || parts.length == 5)) {

                    long id = Long.parseLong(parts[1]);

                    boolean completed = Boolean.parseBoolean(parts[2]);

                    String priority;
                    String encodedText;

                    if (parts.length == 5) {
                        priority = parts[3];
                        encodedText = parts[4];
                    } else {
                        priority = "Medium";
                        encodedText = parts[3];
                    }

                    String text = new String(
                        decoder.decode(encodedText),
                        StandardCharsets.UTF_8
                    );

                    tasks.add(new Task(id, text, completed, priority));

                    nextTaskId = Math.max(nextTaskId, id + 1);
                }

                // Load exams
                if (parts[0].equals("E") && parts.length == 4) {

                    String title = new String(
                        decoder.decode(parts[2]),
                        StandardCharsets.UTF_8
                    );

                    long id = Long.parseLong(parts[1]);

                    exams.add(new Exam(id, title, parts[3]));

                    nextExamId = Math.max(nextExamId, id + 1);
                }

            } catch (Exception e) {

                System.out.println("Skipped an invalid data entry.");
            }
        }
    }

    static void serveWebsite(HttpExchange exchange) throws IOException {

        String requested = exchange.getRequestURI().getPath();

        if (requested.equals("/")) {
            requested = "/index.html";
        }

        Path file = WEB.resolve("." + requested).normalize();

        if (!file.startsWith(WEB) ||
            !Files.exists(file) ||
            Files.isDirectory(file)) {

            send(exchange, 404, "Page not found");
            return;
        }

        String name = file.getFileName().toString();

        if (name.endsWith(".html")) {

            exchange.getResponseHeaders().set(
                "Content-Type", "text/html; charset=UTF-8"
            );

        } else if (name.endsWith(".css")) {

            exchange.getResponseHeaders().set(
                "Content-Type", "text/css; charset=UTF-8"
            );

        } else if (name.endsWith(".js")) {

            exchange.getResponseHeaders().set(
                "Content-Type", "application/javascript; charset=UTF-8"
            );
        }

        byte[] content = Files.readAllBytes(file);

        exchange.sendResponseHeaders(200, content.length);
        exchange.getResponseBody().write(content);
        exchange.close();
    }

    static void send(
        HttpExchange exchange,
        int status,
        String response
    ) throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
