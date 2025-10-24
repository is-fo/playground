package org.example;

import io.javalin.Javalin;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.http.*;
import java.net.URI;
import org.json.JSONObject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;


import static java.nio.charset.StandardCharsets.UTF_8;

public class Main {
    public static void main(String[] args) throws Exception {
        Javalin app = Javalin.create().start(7000);

        // Serve a minimal drag-and-drop HTML UI
        app.get("/", ctx -> ctx.html("""
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <title>Summarizer</title>
  <style>
    body {
      font-family: 'Segoe UI', Roboto, sans-serif;
      display: flex;
      flex-direction: column;
      align-items: center;
      margin: 40px;
      background: #fafafa;
      color: #333;
    }

    h2 {
      margin-bottom: 10px;
    }

    #dropZone {
      width: 400px;
      height: 180px;
      border: 2px dashed #bbb;
      border-radius: 8px;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-top: 30px;
      transition: border-color 0.2s, background 0.2s;
      background: #fff;
    }

    #dropZone.dragover {
      border-color: #0078d7;
      background: #eef6ff;
    }

    label {
      margin-top: 20px;
      font-weight: 500;
    }

    textarea {
      width: 400px;
      height: 80px;
      margin-top: 5px;
      color: black;
      padding: 8px;
      border: 1px solid #ccc;
      border-radius: 6px;
      resize: vertical;
      font-family: inherit;
    }

    button {
      margin-top: 15px;
      padding: 10px 20px;
      border: none;
      border-radius: 6px;
      background: #0078d7;
      color: white;
      font-size: 15px;
      cursor: pointer;
      transition: background 0.2s;
    }

    button:hover {
      background: #005fa3;
    }

    #summary {
      margin-top: 30px;
      white-space: pre-wrap;
      width: 400px;
      padding: 15px;
      background: #fff;
      border-radius: 8px;
      box-shadow: 0 2px 5px rgba(0,0,0,0.1);
    }
  </style>
</head>
<body>
  <h2>Drop a .txt file to summarize</h2>
  <div id="dropZone">Drop file here</div>
  
  <label for="extra">Optional additional context or instructions:</label>
  <textarea id="extra" placeholder="(Optional) Add keywords you are looking for..."></textarea>

  <button id="submitBtn">Summarize</button>

  <div id="summary"></div>

  <script>
    const dropZone = document.getElementById('dropZone');
    let uploadedFile = null;

    dropZone.addEventListener('dragover', e => {
      e.preventDefault();
      dropZone.classList.add('dragover');
    });

    dropZone.addEventListener('dragleave', e => {
      e.preventDefault();
      dropZone.classList.remove('dragover');
    });

    dropZone.addEventListener('drop', e => {
      e.preventDefault();
      dropZone.classList.remove('dragover');
      uploadedFile = e.dataTransfer.files[0];
      dropZone.textContent = uploadedFile.name;
    });

    document.getElementById('submitBtn').addEventListener('click', async () => {
      if (!uploadedFile) {
        alert('Please drop a .txt file first.');
        return;
      }

      const extra = document.getElementById('extra').value;
      const formData = new FormData();
      formData.append('file', uploadedFile);
      formData.append('extra', extra);

      const res = await fetch('/summarize', { method: 'POST', body: formData });
      const text = await res.text();
      document.getElementById('summary').innerText = text;
    });
  </script>
</body>
</html>
"""));

        // Handle file upload and summarization
        app.post("/summarize", ctx -> {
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
                                        System.out.print(".");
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
