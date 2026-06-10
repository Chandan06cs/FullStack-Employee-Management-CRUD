import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.http.*;
import javax.servlet.annotation.WebServlet;

@WebServlet("/employees/*")
public class EmployeeServlet extends HttpServlet {

    private static final String DB_URL = "jdbc:mysql://localhost:3307/employee_management?useSSL=false&allowPublicKeyRetrieval=true";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        response.setContentType("application/json; charset=utf-8");
        PrintWriter out = response.getWriter();

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            out.println("{\"error\": \"Driver not found: " + e.getMessage() + "\"}");
            return;
        }

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id, name, department, salary FROM employees")) {

            StringBuilder json = new StringBuilder("[");
            boolean first = true;
            while (rs.next()) {
                if (!first) {
                    json.append(",");
                }
                first = false;
                json.append("{")
                    .append("\"id\":").append(rs.getInt("id")).append(",")
                    .append("\"name\":\"").append(escapeJson(rs.getString("name"))).append("\",")
                    .append("\"department\":\"").append(escapeJson(rs.getString("department"))).append("\",")
                    .append("\"salary\":").append(rs.getDouble("salary"))
                    .append("}");
            }
            json.append("]");
            out.print(json.toString());

        } catch (SQLException e) {
            response.setStatus(500);
            out.print("{\"error\":\"Database error: " + escapeJson(e.getMessage()) + "\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        response.setContentType("application/json; charset=utf-8");
        PrintWriter out = response.getWriter();

        String pathInfo = request.getPathInfo();
        if (pathInfo == null || pathInfo.equals("/")) {
            out.print("{\"error\":\"Invalid action\"}");
            return;
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            out.println("{\"error\": \"Driver not found\"}");
            return;
        }

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            if (pathInfo.equals("/add")) {
                int id = Integer.parseInt(request.getParameter("id"));
                String name = request.getParameter("name");
                String department = request.getParameter("department");
                double salary = Double.parseDouble(request.getParameter("salary"));

                String sql = "INSERT INTO employees (id, name, department, salary) VALUES (?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, id);
                    pstmt.setString(2, name);
                    pstmt.setString(3, department);
                    pstmt.setDouble(4, salary);
                    pstmt.executeUpdate();
                    out.print("{\"success\":true,\"message\":\"Employee added successfully!\"}");
                }
            } else if (pathInfo.equals("/update")) {
                int id = Integer.parseInt(request.getParameter("id"));
                String name = request.getParameter("name");
                String department = request.getParameter("department");
                double salary = Double.parseDouble(request.getParameter("salary"));

                String sql = "UPDATE employees SET name=?, department=?, salary=? WHERE id=?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, name);
                    pstmt.setString(2, department);
                    pstmt.setDouble(3, salary);
                    pstmt.setInt(4, id);
                    pstmt.executeUpdate();
                    out.print("{\"success\":true,\"message\":\"Employee updated successfully!\"}");
                }
            } else if (pathInfo.equals("/delete")) {
                int id = Integer.parseInt(request.getParameter("id"));

                String sql = "DELETE FROM employees WHERE id=?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, id);
                    pstmt.executeUpdate();
                    out.print("{\"success\":true,\"message\":\"Employee deleted successfully!\"}");
                }
            } else {
                out.print("{\"error\":\"Unknown action\"}");
            }
        } catch (Exception e) {
            out.print("{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private String escapeJson(String val) {
        if (val == null) {
            return "";
        }
        return val.replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
