package Users;
import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalDateTime;

/**
 * Abstract class for all the users, contains their uid, username etc.
 */
public abstract class User {
    private int uid;
    private String username;
    private String passwordHash;
    private int status;
    private LocalDateTime lastLogin;


    /**
     * Constructor for a new user
     */
    public User(String username, String password) throws  IllegalArgumentException{
        if (username == null) {
            throw new IllegalArgumentException("Username given to be null");
        }
        else if (username.isEmpty()) {
            throw new IllegalArgumentException("Username given to be empty");
        }
        if (password == null) {
            throw new IllegalArgumentException("Password given to be null");
        }
        else if (password.isEmpty()) {
            throw new IllegalArgumentException("Password given to be empty");
        }

        this.uid = -1;   // DB assigns real uid
        this.username = username;
        this.passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());
        this.status = 0;
        this.lastLogin = LocalDateTime.now();
    }

    /**
     * Constructor for an existing user
     */
    public User(int uid, String username, String passwordHash, int  status) {
        this.uid = uid;
        this.username = username;
        this.passwordHash = passwordHash;
        this.status = status;
        this.lastLogin = LocalDateTime.now();
    }


    /// Getters
    public int getUid() {return uid;}
    public String getUsername() {return username;}
    public int getStatus() {return status;}
    public LocalDateTime getLastLogin() {return lastLogin;}
    public String getPasswordHash() {return passwordHash;}


    /// Setters
    public void setUsername(String username) throws IllegalArgumentException {
        if (username == null) {
            throw new IllegalArgumentException("Username given to be null");
        }
        else if (username.isEmpty()) {
            throw new IllegalArgumentException("Username given to be empty");
        }

        this.username = username;
    }

    // password is unhashed string
    public void setPasswordHash(String password) throws IllegalArgumentException {
        if (password == null) {
            throw new IllegalArgumentException("Password given to be null");
        }
        else if (password.isEmpty()) {
            throw new IllegalArgumentException("Password given to be empty");
        }

        this.passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());
    }

    public void setStatus(int status) throws IllegalArgumentException {
        if (status < 0 || status > 1) {
            throw new IllegalArgumentException("Status given to be invalid");
        }
        this.status = status;
    }


    /// Methods
    /**
     * Checks if the plaintext password is correct
     */
    public boolean checkPassword(String password) throws IllegalArgumentException {
        if (password == null) {
            throw new IllegalArgumentException("Password given to be null");
        }
        else if (password.isEmpty()) {
            throw new IllegalArgumentException("Password given to be empty");
        }

        return BCrypt.checkpw(password, passwordHash);
    }


    public static void main(String[] args) {
        String plainPassword = "admin";
        String salt = BCrypt.gensalt();
        String hash = BCrypt.hashpw(plainPassword, salt);
        System.out.println(hash);
    }
}
