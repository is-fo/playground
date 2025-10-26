package org.example.controller.identifier;

import io.javalin.Javalin;
import org.example.controller.WebPage;
import org.json.JSONObject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

public class ViewerPage implements WebPage {

    //private final String MODEL = "moondream:1.8b";
    private final String MODEL = "llava-llama3:8b";

    @Override
    public String getPath() {
        return "/viewer";
    }

    @Override
    public String getTitle() {
        return "Viewer";
    }

    @Override
    public void register(Javalin app) {
        app.get(this.getPath(), ctx -> ctx.html(Files.readString(Path.of("src/main/resources/static/html/viewer.html"))));

        app.post(this.getPath(), ctx -> {
            try {
                JSONObject req = new JSONObject(ctx.body());
                String imageData = req.optString("image", null);

                if (imageData == null || imageData.isEmpty()) {
                    ctx.status(400).result("No image data provided");
                    return;
                }

                // Strip off "data:image/jpeg;base64," if present
                if (imageData.startsWith("data:image")) {
                    int commaIdx = imageData.indexOf(',');
                    if (commaIdx != -1) {
                        imageData = imageData.substring(commaIdx + 1);
                    }
                }

                // Build Ollama request for vision model
                JSONObject body = new JSONObject();
                body.put("model", MODEL);
                body.put("prompt", "Which famous person or fictional character does this person look most like?");
                body.put("images", new String[]{imageData});

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:11434/api/generate"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                        .build();

                HttpClient client = HttpClient.newHttpClient();
                StringBuilder result = new StringBuilder();
                ObjectMapper mapper = new ObjectMapper();

                // Stream Ollama's response
                var response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.trim().isEmpty()) continue;
                        JsonNode node = mapper.readTree(line);
                        if (node.has("response")) {
                            result.append(node.get("response").asString());
                        }
                    }
                }

                System.out.println(result.toString().trim());

                ctx.result(result.toString().trim());

            } catch (Exception e) {
                e.printStackTrace();
                ctx.status(500).result("Error processing frame: " + e.getMessage());
            }
        });
    }
}
