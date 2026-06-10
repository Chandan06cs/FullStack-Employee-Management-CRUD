import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class WebServer {

    public static void main(String[] args) throws Exception {
        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Serve index.html for root "/"
        server.createContext("/", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String path = exchange.getRequestURI().getPath();
                if (path.equals("/") || path.equals("/index.html")) {
                    File file = new File("index.html");
                    if (!file.exists()) {
                        String error = "index.html not found";
                        exchange.sendResponseHeaders(404, error.length());
                        try (OutputStream os = exchange.getResponseBody()) {
                            os.write(error.getBytes());
                        }
                        return;
                    }
                    byte[] bytes = Files.readAllBytes(Paths.get("index.html"));
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
                    exchange.sendResponseHeaders(200, bytes.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(bytes);
                    }
                } else {
                    String error = "404 Not Found";
                    exchange.sendResponseHeaders(404, error.length());
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(error.getBytes());
                    }
                }
            }
        });

        // Route Context for Servlet Mapping
        server.createContext("/employees", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String method = exchange.getRequestMethod();
                String path = exchange.getRequestURI().getPath(); // e.g., /employees/add or /employees
                
                // Parse POST parameters if applicable
                Map<String, String> parameters = new HashMap<>();
                if ("POST".equalsIgnoreCase(method)) {
                    try (InputStream is = exchange.getRequestBody();
                         ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                        byte[] buffer = new byte[1024];
                        int len;
                        while ((len = is.read(buffer)) != -1) {
                            bos.write(buffer, 0, len);
                        }
                        String body = bos.toString(StandardCharsets.UTF_8);
                        parameters = parseQuery(body);
                    }
                }

                final String servletPath = "/employees";
                final String pathInfo = path.equals(servletPath) ? null : path.substring(servletPath.length());
                final Map<String, String> finalParams = parameters;

                // Mock Servlet Request
                HttpServletRequest req = new HttpServletRequest() {
                    @Override
                    public String getParameter(String name) {
                        return finalParams.get(name);
                    }

                    @Override
                    public String getPathInfo() {
                        return pathInfo;
                    }
                };

                // Mock Servlet Response
                StringWriter servletOutput = new StringWriter();
                PrintWriter writer = new PrintWriter(servletOutput);

                class ResponseMock implements HttpServletResponse {
                    private String contentType = "application/json";
                    private int status = 200;

                    @Override
                    public void setContentType(String type) {
                        this.contentType = type;
                    }

                    @Override
                    public PrintWriter getWriter() throws IOException {
                        return writer;
                    }

                    public String getContentType() {
                        return contentType;
                    }

                    public void setStatus(int sc) {
                        this.status = sc;
                    }

                    public int getStatus() {
                        return status;
                    }
                }

                ResponseMock resp = new ResponseMock();

                try {
                    // Invoke EmployeeServlet
                    EmployeeServlet servlet = new EmployeeServlet();
                    servlet.service(req, resp, method);
                    writer.flush();

                    byte[] responseBytes = servletOutput.toString().getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", resp.getContentType() + "; charset=utf-8");
                    exchange.sendResponseHeaders(resp.getStatus(), responseBytes.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(responseBytes);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    String error = "{\"error\":\"500 Internal Error: " + e.getMessage() + "\"}";
                    exchange.sendResponseHeaders(500, error.length());
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(error.getBytes());
                    }
                }
            }
        });

        System.out.println("==================================================");
        System.out.println(" Employee Web Dashboard started successfully!");
        System.out.println(" Connecting to database on port 3307...");
        System.out.println(" Open your browser and navigate to:");
        System.out.println(" http://localhost:" + port + "/");
        System.out.println("==================================================");
        server.start();
    }

    private static Map<String, String> parseQuery(String query) throws UnsupportedEncodingException {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.isEmpty()) {
            return params;
        }
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf("=");
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), "UTF-8");
                String value = URLDecoder.decode(pair.substring(idx + 1), "UTF-8");
                params.put(key, value);
            } else {
                String key = URLDecoder.decode(pair, "UTF-8");
                params.put(key, "");
            }
        }
        return params;
    }
}
