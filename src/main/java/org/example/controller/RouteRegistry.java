package org.example.controller;

import io.javalin.Javalin;
import org.example.controller.identifier.CameraPage;
import org.example.controller.identifier.ViewerPage;
import org.example.controller.summarizer.SummarizerPage;

import java.util.List;

public class RouteRegistry {

    private final List<WebPage> pages = List.of(
            new SummarizerPage(),
            new ViewerPage(),
            new CameraPage()
    );

    public void registerAll(Javalin app) {
        for (WebPage page : pages) {
            page.register(app);
        }
        app.get("/", ctx -> {
            StringBuilder html = new StringBuilder("<!DOCTYPE html><html><head><title>Index</title></head><body>");
            html.append("<h1>Available Pages</h1>");
            for (WebPage page : getPages()) {
                html.append("<form action=\"")
                        .append(page.getPath())
                        .append("\" method=\"get\">")
                        .append("<button type=\"submit\">")
                        .append(page.getTitle())
                        .append("</button></form>");
            }
            html.append("</body></html>");
            ctx.html(html.toString());
        });
    }

    public List<WebPage> getPages() {
        return pages;
    }
}
