package org.example;

import io.javalin.Javalin;
import org.eclipse.jetty.server.*;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.example.controller.RouteRegistry;
import org.example.controller.identifier.WebRTCServer;

import java.net.InetAddress;

public class Main {
    public static void main(String[] args) throws Exception {
        Javalin app = Javalin.create(cfg -> {

            // Serve static files (HTML, JS, etc.)
            cfg.staticFiles.add("/static/html");

            // Enable HTTPS by modifying Jetty directly
            cfg.jetty.modifyServer(server -> {
                // Remove the default HTTP connector
                for (Connector connector : server.getConnectors()) {
                    server.removeConnector(connector);
                }

                // Set up SSL context (point to your keystore)
                SslContextFactory.Server sslContextFactory = new SslContextFactory.Server();
                sslContextFactory.setKeyStorePath("keystore.jks");
                sslContextFactory.setKeyStorePassword("password");

                // HTTPS configuration
                HttpConfiguration httpsConfig = new HttpConfiguration();
                httpsConfig.addCustomizer(new SecureRequestCustomizer());

                // Create HTTPS connector
                ServerConnector sslConnector = new ServerConnector(
                        server,
                        new SslConnectionFactory(sslContextFactory, "http/1.1"),
                        new HttpConnectionFactory(httpsConfig)
                );
                sslConnector.setPort(7000);
                server.addConnector(sslConnector);
            });

        }).start("0.0.0.0", 7000);

        System.out.println("Server running on: https://" + InetAddress.getLocalHost().getHostAddress() + ":7000");

        // Register routes and WebRTC signaling
        new RouteRegistry().registerAll(app);
        new WebRTCServer().register(app);
    }
}
