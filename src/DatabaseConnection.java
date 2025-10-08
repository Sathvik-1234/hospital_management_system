import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages the connection to the MySQL database.
 * This class centralizes the database connection logic.
 */
public class DatabaseConnection {

    // --- IMPORTANT ---
    // Replace these placeholder values with your actual MySQL database credentials.
    // It is a security best practice to not hardcode credentials directly in the source code,
    // especially when pushing to a public repository like GitHub.
    // For a real-world application, consider using environment variables or a configuration file.

    private static final String URL = "jdbc:mysql://YOUR_DATABASE_HOST:PORT/hospital_db";
    private static final String USER = "YOUR_USERNAME";
    private static final String PASSWORD = "YOUR_PASSWORD";

    /**
     * Attempts to establish a connection to the database.
     * @return A Connection object to the database.
     * @throws SQLException if a database access error occurs.
     */
    public static Connection getConnection() throws SQLException {
        // This line loads the MySQL JDBC driver.
        // Modern JDBC drivers (Type 4) often don't require this, but it's good practice for compatibility.
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            // This error means the MySQL Connector/J JAR is not in the classpath.
            throw new SQLException("MySQL JDBC Driver not found!", e);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}

