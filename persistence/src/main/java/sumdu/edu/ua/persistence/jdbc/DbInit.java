package sumdu.edu.ua.persistence.jdbc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class DbInit {
    private static final Logger log = LoggerFactory.getLogger(DbInit.class);

    private DbInit() {
    }

    public static void init() {
        try (Connection c = Db.get(); Statement st = c.createStatement()) {
            runScript(st, "schema.sql");
            try (var rs = st.executeQuery("select count(*) from books")) {
                rs.next();
                if (rs.getLong(1) == 0) {
                    runScript(st, "data.sql");
                    log.info("Demo data loaded");
                }
            }
            log.info("DB schema ready ({})", Db.url());
        } catch (SQLException | IOException e) {
            throw new DataAccessException("DB schema init failed", e);
        }
    }

    private static void runScript(Statement st, String name) throws IOException, SQLException {
        try (InputStream in = DbInit.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException(name + " not found in resources");
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            for (String cmd : sql.split(";")) {
                String clean = cmd.lines()
                        .filter(l -> !l.trim().startsWith("--"))
                        .reduce("", (a, b) -> a + b + "\n");
                if (!clean.isBlank()) {
                    st.execute(clean);
                }
            }
        }
    }
}
