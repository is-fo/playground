package org.example.controller.summarizer;

import io.javalin.Javalin;
import org.example.controller.WebPage;
import org.json.JSONObject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.charset.StandardCharsets.UTF_8;

public class SummarizerPage implements WebPage {
    @Override
    public String getPath() {
        return "/summarize";
    }

    @Override
    public String getTitle() {
        return "Summarize";
    }

    public void register(Javalin app) {
        app.get(this.getPath(), ctx -> ctx.html(Files.readString(Path.of("src/main/resources/static/html/summarize.html"))));

        app.post(this.getPath(), ctx -> {
            System.out.println("Posting initialized...");
            var uploadedFile = ctx.uploadedFile("file");
            if (uploadedFile == null) {
                ctx.status(400).result("No file uploaded");
                return;
            }
            System.out.println("Parsing text file: " + uploadedFile.filename());

            // Read uploaded text file
            String text;
            try (InputStream in = uploadedFile.content()) {
                text = new String(in.readAllBytes(), UTF_8);
                text = text.split("DISCLAIMER:")[0];
            }

            System.out.println("Text length: " + text.length());

            String extra = ctx.formParam("extra");
            extra = (extra != null) ? extra : "the text provided.";

            System.out.println("Extra instructions length: " + extra.length());

            System.out.println("Building Ollama request...");
            // Build Ollama request
            JSONObject body = new JSONObject();
            body.put("model", "llama3.1:8b"); // change to your installed model
            body.put("prompt",
                    "Summarize the following text, keeping only the content relevant to " +
                            extra +
                            ". Remove any introductory phrases (like 'Based on the text…')" +
                            " and closing statements (like 'If you have any further questions…')." +
                            " Output only the key points directly related to " +
                            extra +
                            "\n\n" +
                            text
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:11434/api/generate"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();

            HttpClient client = HttpClient.newHttpClient();
            StringBuilder summary = new StringBuilder();

            System.out.println("Sending request asynchronously...");
            System.out.println("=== Stream starting ===");
            ObjectMapper mapper = new ObjectMapper();
            client.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
                    .thenAccept(response -> {
                        try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(response.body())
                        )) {
                            String line;
                            while ((line = reader.readLine()) != null) {
                                JsonNode node = mapper.readTree(line);
                                summary.append(node.get("response").asString());
                                if ((System.nanoTime() & 1) == 0) System.out.print(".");
                            }
                            System.out.println();
                            System.out.println("=== Stream complete ===");
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }).join();
            ctx.result(summary.toString().trim());
        });
    }
}
