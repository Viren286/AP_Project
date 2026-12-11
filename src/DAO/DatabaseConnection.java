package DAO;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    // Now dynamic based on config file
    private static final String BASE_URL = Configuration.getDbUrl();
    private static final String USERNAME = Configuration.getDbUser();
    private static final String PASSWORD = Configuration.getDbPassword();

    // Database Names
    private static final String DB_ERP = "erp";
    private static final String DB_AUTH = "auth_db";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
    }

    public static Connection getErpConnection() throws SQLException {
        return DriverManager.getConnection(
                BASE_URL + DB_ERP + "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
                USERNAME,
                PASSWORD
        );
    }

    public static Connection getAuthConnection() throws SQLException {
        return DriverManager.getConnection(
                BASE_URL + DB_AUTH + "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
                USERNAME,
                PASSWORD
        );
    }

    public static Connection getConnection() throws SQLException {
        return getErpConnection();
    }
}