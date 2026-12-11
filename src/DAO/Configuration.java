package DAO;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class Configuration {
    private static final Properties props = new Properties();

    static {
        try (FileInputStream fis = new FileInputStream("db_config.properties")) {
            props.load(fis);
        } catch (IOException e) {
            System.err.println("WARNING: Could not find 'db_config.properties'. Using defaults.");
            System.err.println("Please create this file in the project root.");
        }
    }

    public static String getDbUser() {
        return props.getProperty("db.user", "root");
    }

    public static String getDbPassword() {
        return props.getProperty("db.password", "");
    }

    public static String getDbUrl() {
        return props.getProperty("db.url", "jdbc:mysql://localhost:3306/");
    }

    public static String getMysqlBinPath() {
        String path = props.getProperty("mysql.bin.path", "");
        // Ensure it ends with a slash if not empty
        if (!path.isEmpty() && !path.endsWith("/") && !path.endsWith("\\")) {
            return path + File.separator;
        }
        return path;
    }
}