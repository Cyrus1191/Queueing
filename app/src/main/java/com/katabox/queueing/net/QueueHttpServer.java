package com.katabox.queueing.net;

import com.katabox.queueing.data.QueueRepository;
import com.katabox.queueing.model.QueueSnapshot;
import com.katabox.queueing.model.ServiceType;
import com.katabox.queueing.model.Ticket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tiny LAN HTTP server for phone monitor/control.
 * No NanoHTTPD dependency — keeps APK small for Kata Box 2.
 */
public class QueueHttpServer {

    public static final int PORT = 8080;

    private final QueueRepository repository;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final ExecutorService acceptPool = Executors.newSingleThreadExecutor();
    private final ExecutorService workerPool = Executors.newFixedThreadPool(2);
    private ServerSocket serverSocket;

    public QueueHttpServer(QueueRepository repository) {
        this.repository = repository;
    }

    public void start() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        acceptPool.execute(() -> {
            try {
                serverSocket = new ServerSocket(PORT);
                serverSocket.setReuseAddress(true);
                while (running.get()) {
                    try {
                        final Socket socket = serverSocket.accept();
                        workerPool.execute(() -> handleClient(socket));
                    } catch (SocketException se) {
                        if (running.get()) {
                            // transient accept error
                        }
                    } catch (IOException ignored) {
                        // keep listening
                    }
                }
            } catch (IOException ignored) {
                running.set(false);
            }
        });
    }

    public void stop() {
        running.set(false);
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
        acceptPool.shutdownNow();
        workerPool.shutdownNow();
    }

    public boolean isRunning() {
        return running.get();
    }

    private void handleClient(Socket socket) {
        try {
            socket.setSoTimeout(5000);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), Charset.forName("UTF-8")));
            String requestLine = reader.readLine();
            if (requestLine == null || requestLine.isEmpty()) {
                socket.close();
                return;
            }

            // Drain headers (and ignore body for our tiny API)
            String line;
            int contentLength = 0;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                String lower = line.toLowerCase(Locale.US);
                if (lower.startsWith("content-length:")) {
                    try {
                        contentLength = Integer.parseInt(line.substring(15).trim());
                    } catch (NumberFormatException ignored) {
                        contentLength = 0;
                    }
                }
            }
            if (contentLength > 0 && contentLength < 2048) {
                char[] sink = new char[contentLength];
                //noinspection ResultOfMethodCallIgnored
                reader.read(sink, 0, contentLength);
            }

            String[] parts = requestLine.split(" ");
            String method = parts.length > 0 ? parts[0].toUpperCase(Locale.US) : "GET";
            String path = parts.length > 1 ? parts[1] : "/";
            int q = path.indexOf('?');
            String query = q >= 0 ? path.substring(q + 1) : "";
            if (q >= 0) {
                path = path.substring(0, q);
            }

            Response response = route(method, path, query);
            writeResponse(socket.getOutputStream(), response);
        } catch (Exception ignored) {
            // drop bad clients quietly
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private Response route(String method, String path, String query) {
        if ("GET".equals(method) && ("/".equals(path) || "/index.html".equals(path))) {
            return Response.html(200, MobileMonitorPage.HTML);
        }
        if ("GET".equals(method) && "/api/status".equals(path)) {
            return Response.json(200, toJson(repository.snapshot(), repository.getActiveCounter()));
        }
        if ("POST".equals(method) && "/api/next".equals(path)) {
            Ticket ticket = repository.callNext(repository.getActiveCounter());
            return actionJson(ticket, "called");
        }
        if ("POST".equals(method) && "/api/recall".equals(path)) {
            Ticket ticket = repository.recall();
            return actionJson(ticket, "recalled");
        }
        if ("POST".equals(method) && "/api/skip".equals(path)) {
            Ticket ticket = repository.skipCurrent(repository.getActiveCounter());
            return actionJson(ticket, "skipped_to");
        }
        if ("POST".equals(method) && "/api/done".equals(path)) {
            repository.completeCurrent();
            return Response.json(200, "{\"ok\":true,\"action\":\"done\"}");
        }
        if ("POST".equals(method) && "/api/ticket".equals(path)) {
            ServiceType service = parseService(query);
            Ticket ticket = repository.issueTicket(service);
            if (ticket == null) {
                return Response.json(429, "{\"ok\":false,\"error\":\"queue_full\"}");
            }
            return Response.json(200, "{\"ok\":true,\"ticket\":\"" + ticket.getNumber()
                    + "\",\"service\":\"" + service.name() + "\"}");
        }
        if ("POST".equals(method) && "/api/counter".equals(path)) {
            int id = parseIntParam(query, "id", repository.getActiveCounter());
            repository.setActiveCounter(id);
            return Response.json(200, "{\"ok\":true,\"counter\":" + repository.getActiveCounter() + "}");
        }
        return Response.json(404, "{\"ok\":false,\"error\":\"not_found\"}");
    }

    private Response actionJson(Ticket ticket, String action) {
        if (ticket == null) {
            return Response.json(200, "{\"ok\":false,\"action\":\"" + action + "\",\"error\":\"empty\"}");
        }
        return Response.json(200, "{\"ok\":true,\"action\":\"" + action
                + "\",\"ticket\":\"" + ticket.getNumber() + "\"}");
    }

    private static ServiceType parseService(String query) {
        String value = queryParam(query, "service");
        if (value == null) {
            return ServiceType.GENERAL;
        }
        try {
            return ServiceType.valueOf(value.toUpperCase(Locale.US));
        } catch (IllegalArgumentException ex) {
            if (value.length() == 1) {
                return ServiceType.fromPrefix(Character.toUpperCase(value.charAt(0)));
            }
            return ServiceType.GENERAL;
        }
    }

    private static int parseIntParam(String query, String key, int fallback) {
        String value = queryParam(query, key);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static String queryParam(String query, String key) {
        if (query == null || query.isEmpty()) {
            return null;
        }
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int eq = pair.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String k = pair.substring(0, eq);
            if (k.equalsIgnoreCase(key)) {
                return pair.substring(eq + 1);
            }
        }
        return null;
    }

    private static String toJson(QueueSnapshot snap, int counter) {
        StringBuilder sb = new StringBuilder(256);
        sb.append("{\"nowServing\":\"").append(escape(snap.getNowServing())).append("\",");
        sb.append("\"servingCounter\":").append(snap.getServingCounter()).append(',');
        sb.append("\"waitingCount\":").append(snap.getWaitingCount()).append(',');
        sb.append("\"activeCounter\":").append(counter).append(',');
        sb.append("\"waiting\":");
        appendStringArray(sb, snap.getWaitingNumbers());
        sb.append(",\"recent\":");
        appendStringArray(sb, snap.getRecentCalled());
        sb.append('}');
        return sb.toString();
    }

    private static void appendStringArray(StringBuilder sb, List<String> values) {
        sb.append('[');
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('"').append(escape(values.get(i))).append('"');
        }
        sb.append(']');
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void writeResponse(OutputStream out, Response response) throws IOException {
        byte[] body = response.body.getBytes(Charset.forName("UTF-8"));
        String header = "HTTP/1.1 " + response.code + " OK\r\n"
                + "Content-Type: " + response.contentType + "; charset=utf-8\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Connection: close\r\n"
                + "Access-Control-Allow-Origin: *\r\n"
                + "Cache-Control: no-store\r\n"
                + "\r\n";
        out.write(header.getBytes(Charset.forName("UTF-8")));
        out.write(body);
        out.flush();
    }

    private static final class Response {
        final int code;
        final String contentType;
        final String body;

        Response(int code, String contentType, String body) {
            this.code = code;
            this.contentType = contentType;
            this.body = body;
        }

        static Response html(int code, String body) {
            return new Response(code, "text/html", body);
        }

        static Response json(int code, String body) {
            return new Response(code, "application/json", body);
        }
    }
}
