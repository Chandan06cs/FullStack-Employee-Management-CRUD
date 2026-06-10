package javax.servlet.http;

import java.io.IOException;
import javax.servlet.ServletException;

public class HttpServlet {
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Default implementation
    }
    
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Default implementation
    }

    public void service(HttpServletRequest req, HttpServletResponse resp, String method) throws ServletException, IOException {
        if ("GET".equalsIgnoreCase(method)) {
            doGet(req, resp);
        } else if ("POST".equalsIgnoreCase(method)) {
            doPost(req, resp);
        }
    }
}
