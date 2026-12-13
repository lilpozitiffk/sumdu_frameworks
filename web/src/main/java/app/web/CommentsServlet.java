package app.web;

import app.db.CommentDao;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;

public class CommentsServlet extends HttpServlet {
    private static final Logger log = LoggerFactory.getLogger(CommentsServlet.class);

    static final int AUTHOR_MAX = 64;
    static final int TEXT_MAX = 1000;

    private final CommentDao dao = new CommentDao();
    private final ObjectMapper om = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        try {
            var list = dao.list();
            om.writeValue(resp.getWriter(), list);
        } catch (SQLException e) {
            log.error("GET /comments failed", e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "DB error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");

        String author = trim(req.getParameter("author"));
        String text = trim(req.getParameter("text"));
        String error = validate(author, text);
        if (error != null) {
            log.warn("Validation failed: {}", error);
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, error);
            return;
        }

        try {
            long id = dao.add(author, text);
            log.info("New comment id={} author='{}' length={}", id, author, text.length());
            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
        } catch (SQLException e) {
            log.error("POST /comments failed", e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "DB error");
        }
    }

    static String trim(String s) {
        return s == null ? null : s.trim();
    }

    static String validate(String author, String text) {
        if (author == null || author.isEmpty()) return "author is required";
        if (author.length() > AUTHOR_MAX) return "author must be <= " + AUTHOR_MAX + " chars";
        if (text == null || text.isEmpty()) return "text is required";
        if (text.length() > TEXT_MAX) return "text must be <= " + TEXT_MAX + " chars";
        return null;
    }
}
