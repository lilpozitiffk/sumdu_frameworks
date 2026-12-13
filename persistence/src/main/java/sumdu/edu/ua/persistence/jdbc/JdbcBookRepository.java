package sumdu.edu.ua.persistence.jdbc;

import org.springframework.stereotype.Repository;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcBookRepository implements CatalogRepositoryPort {
    private static final Map<String, String> COLUMNS = Map.of(
            "id", "id", "title", "title", "author", "author", "pubYear", "pub_year");

    @Override
    public Page<Book> search(String query, PageRequest request) {
        boolean filter = query != null && !query.isBlank();
        String where = filter ? " where lower(title) like ? or lower(author) like ?" : "";
        String column = COLUMNS.get(request.sort().field());
        if (column == null) {
            throw new IllegalArgumentException("unknown sort field " + request.sort().field());
        }
        String order = " order by " + column + (request.sort().ascending() ? " asc" : " desc") + ", id asc";
        String pattern = filter ? "%" + query.toLowerCase() + "%" : null;

        try (var c = Db.get()) {
            List<Book> items = new ArrayList<>();
            try (var ps = c.prepareStatement(
                    "select id, title, author, pub_year from books" + where + order + " limit ? offset ?")) {
                int i = 1;
                if (filter) {
                    ps.setString(i++, pattern);
                    ps.setString(i++, pattern);
                }
                ps.setInt(i++, request.size());
                ps.setInt(i, request.offset());
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(map(rs));
                    }
                }
            }
            long total;
            try (var ps = c.prepareStatement("select count(*) from books" + where)) {
                if (filter) {
                    ps.setString(1, pattern);
                    ps.setString(2, pattern);
                }
                try (var rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }
            return Page.of(items, request, total);
        } catch (SQLException e) {
            throw new DataAccessException("search books failed", e);
        }
    }

    @Override
    public Optional<Book> findById(long id) {
        try (var c = Db.get();
             var ps = c.prepareStatement("select id, title, author, pub_year from books where id = ?")) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("find book failed", e);
        }
    }

    @Override
    public Book add(String title, String author, int pubYear) {
        try (var c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "insert into books(title, author, pub_year) values (?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setInt(3, pubYear);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Book(keys.getLong(1), title, author, pubYear);
            }
        } catch (SQLException e) {
            throw new DataAccessException("insert book failed", e);
        }
    }

    private static Book map(ResultSet rs) throws SQLException {
        return new Book(rs.getLong("id"), rs.getString("title"), rs.getString("author"), rs.getInt("pub_year"));
    }
}
