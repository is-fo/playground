package org.example.controller;

import io.javalin.Javalin;

public interface WebPage {
    String getPath();
    String getTitle();
    void register(Javalin app);
}
