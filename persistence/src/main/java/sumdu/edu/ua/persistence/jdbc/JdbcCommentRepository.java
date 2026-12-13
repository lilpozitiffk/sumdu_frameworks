package sumdu.edu.ua.persistence.jdbc;

import org.springframework.stereotype.Repository;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.port.CommentRepositoryPort;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcCommentRepository implements CommentRepositoryPort {
    private static final String COLS = "id, book_id, author, text, created_at";

    @Override
    public Comment add(long bookId, String author, String text) {
        try (var c = Db.get();
             var ps = c.prepareStatement(
                     "insert into comments(book_id, author, text) values (?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, bookId);
            ps.setString(2, author);
            ps.setString(3, text);
            ps.executeUpdate();
            long id;
            try (var keys = ps.getGeneratedKeys()) {
                keys.next();
                id = keys.getLong(1);
            }
            return findById(bookId, id).orElseThrow();
        } catch (SQLException e) {
            throw new DataAccessException("insert comment failed", e);
        }
    }

    @Override
    public Page<Comment> list(long bookId, String author, Instant since, PageRequest request) {
        StringBuilder where = new StringBuilder(" where book_id = ?");
        List<Object> args = new ArrayList<>();
        args.add(bookId);
        if (author != null) {
            where.append(" and lower(author) like ?");
            args.add("%" + author.toLowerCase() + "%");
        }
        if (since != null) {
            where.append(" and created_at >= ?");
            args.add(Timestamp.from(since));
        }
        try (var c = Db.get()) {
            List<Comment> items = new ArrayList<>();
            try (var ps = c.prepareStatement("select " + COLS + " from comments" + where
                    + " order by created_at desc, id desc limit ? offset ?")) {
                int i = bind(ps, args);
                ps.setInt(i++, request.size());
                ps.setInt(i, request.offset());
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(map(rs));
                    }
                }
            }
            long total;
            try (var ps = c.prepareStatement("select count(*) from comments" + where)) {
                bind(ps, args);
                try (var rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }
            return Page.of(items, request, total);
        } catch (SQLException e) {
            throw new DataAccessException("list comments failed", e);
        }
    }

    @Override
    public Optional<Comment> findById(long bookId, long commentId) {
        try (var c = Db.get();
             var ps = c.prepareStatement("select " + COLS + " from comments where id = ? and book_id = ?")) {
            ps.setLong(1, commentId);
            ps.setLong(2, bookId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("find comment failed", e);
        }
    }

    @Override
    public boolean delete(long bookId, long commentId) {
        try (var c = Db.get();
             var ps = c.prepareStatement("delete from comments where id = ? and book_id = ?")) {
            ps.setLong(1, commentId);
            ps.setLong(2, bookId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("delete comment failed", e);
        }
    }

    private static int bind(PreparedStatement ps, List<Object> args) throws SQLException {
        int i = 1;
        for (Object a : args) {
            ps.setObject(i++, a);
        }
        return i;
    }

    private static Comment map(ResultSet rs) throws SQLException {
        return new Comment(rs.getLong("id"), rs.getLong("book_id"), rs.getString("author"),
                rs.getString("text"), rs.getTimestamp("created_at").toInstant());
    }
}
