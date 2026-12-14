package sumdu.edu.ua.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

final class FakeResend {
    record Email(String authorization, JsonNode json) {
        String to() {
            return json.get("to").get(0).asText();
        }

        String subject() {
            return json.get("subject").asText();
        }

        String html() {
            return json.get("html").asText();
        }

        String from() {
            return json.get("from").asText();
        }
    }

    private static final ObjectMapper JSON = new ObjectMapper();
    private final HttpServer server;
    private final List<Email> received = new CopyOnWriteArrayList<>();

    FakeResend() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/emails", exchange -> {
            try (InputStream body = exchange.getRequestBody()) {
                String text = new String(body.readAllBytes(), StandardCharsets.UTF_8);
                received.add(new Email(exchange.getRequestHeaders().getFirst("Authorization"), JSON.readTree(text)));
            }
            byte[] answer = "{\"id\":\"test-email-id\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    List<Email> received() {
        return received;
    }

    void clear() {
        received.clear();
    }
}
