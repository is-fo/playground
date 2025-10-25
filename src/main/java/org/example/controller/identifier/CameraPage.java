package org.example.controller.identifier;

import io.javalin.Javalin;
import org.example.controller.WebPage;

import java.nio.file.Files;
import java.nio.file.Path;

public class CameraPage implements WebPage {
    @Override
    public String getPath() {
        return "/camera";
    }

    @Override
    public String getTitle() {
        return "Camera";
    }

    @Override
    public void register(Javalin app) {
        app.get(this.getPath(), ctx -> ctx.html(Files.readString(Path.of("src/main/resources/static/html/camera.html"))));
    }
}
