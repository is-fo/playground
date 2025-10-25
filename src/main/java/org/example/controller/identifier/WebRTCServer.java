package org.example.controller.identifier;

import io.javalin.Javalin;
import io.javalin.websocket.WsContext;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class WebRTCServer {

    Set<WsContext> clients = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public void register(Javalin app) {
        app.ws("/signal", ws -> {
            ws.onConnect(ctx -> {
                clients.add(ctx);
                System.out.println("Client connected: " + ctx.sessionId());
            });

            ws.onClose(ctx -> {
                clients.remove(ctx);
                System.out.println("Client disconnected: " + ctx.sessionId());
            });

            ws.onMessage(ctx -> {
                for (WsContext client : clients) {
                    if (!client.equals(ctx) && client.session.isOpen()) {
                        client.send(ctx.message());
                        System.out.println("Sent: " + ctx.message());
                    }
                }
            });
        });
    }
}
