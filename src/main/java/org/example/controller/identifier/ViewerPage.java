package org.example.controller.identifier;

import io.javalin.Javalin;
import org.example.controller.WebPage;

import java.nio.file.Files;
import java.nio.file.Path;

public class ViewerPage implements WebPage {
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
    }
}
