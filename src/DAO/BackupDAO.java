package DAO;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class BackupDAO {
    // Use Configuration class
    private static final String DB_USER = Configuration.getDbUser();
    private static final String DB_PASS = Configuration.getDbPassword();

    private static final String[] DB_NAMES = {"erp", "auth_db"};

    // Dynamic Path
    private static final String MYSQL_BIN_PATH = Configuration.getMysqlBinPath();

    public String performBackup(String savePath) {
        try {
            List<String> command = new ArrayList<>();
            command.add(MYSQL_BIN_PATH + "mysqldump");
            command.add("-u" + DB_USER);
            command.add("-p" + DB_PASS);
            command.add("--databases");
            command.add(DB_NAMES[0]);
            command.add(DB_NAMES[1]);
            command.add("-r");
            command.add(savePath);

            return executeCommand(command, "Backup");
        } catch (Exception e) {
            return "Backup Error: " + e.getMessage();
        }
    }

    public String performRestore(String sourcePath) {
        try {
            List<String> command = new ArrayList<>();
            command.add(MYSQL_BIN_PATH + "mysql");
            command.add("-u" + DB_USER);
            command.add("-p" + DB_PASS);

            return executeRestoreCommand(command, sourcePath);
        } catch (Exception e) {
            return "Restore Error: " + e.getMessage();
        }
    }

    private String executeCommand(List<String> command, String actionName) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            while (reader.readLine() != null) {}
        }
        int exitCode = process.waitFor();
        return exitCode == 0 ? actionName + " Successful" : actionName + " Failed (Exit Code: " + exitCode + ")";
    }

    private String executeRestoreCommand(List<String> command, String sourcePath) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        try (java.io.OutputStream stdin = process.getOutputStream();
             java.io.FileInputStream fis = new java.io.FileInputStream(sourcePath)) {
            byte[] buffer = new byte[4096];
            int length;
            while ((length = fis.read(buffer)) > 0) stdin.write(buffer, 0, length);
            stdin.flush();
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            while (reader.readLine() != null) {}
        }
        return process.waitFor() == 0 ? "Restore Successful" : "Restore Failed";
    }
}