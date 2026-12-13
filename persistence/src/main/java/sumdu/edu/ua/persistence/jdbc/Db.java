package sumdu.edu.ua.persistence.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Db {
    public static final String DEFAULT_URL = "jdbc:h2:file:./data/library;AUTO_SERVER=TRUE";

    static {
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private static volatile String configuredUrl;

    private Db() {
    }

    public static void useUrl(String url) {
        configuredUrl = url;
    }

    public static String url() {
        String url = configuredUrl;
        return url != null ? url : System.getProperty("db.url", DEFAULT_URL);
    }

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(url(), "sa", "");
    }
}
