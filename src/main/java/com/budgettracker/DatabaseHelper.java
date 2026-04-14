package com.budgettracker;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DatabaseHelper manages all SQLite database operations for the
 * Student Budget Tracker application.
 *
 * <p>Every query uses {@link PreparedStatement} to prevent SQL injection
 * and ensure type-safe parameter binding.</p>
 *
 * <h3>Schema</h3>
 * <ul>
 *   <li><b>users</b> — id (INTEGER PK), username (TEXT UNIQUE), password (TEXT)</li>
 *   <li><b>transactions</b> — id (INTEGER PK), user_id (INTEGER FK → users.id),
 *       amount (REAL), category (TEXT), date (TEXT ISO-8601), type (TEXT: INCOME | EXPENSE)</li>
 * </ul>
 */
public class DatabaseHelper {

    // ---------------------------------------------------------------------------
    //  Constants
    // ---------------------------------------------------------------------------

    private static final String DB_URL = "jdbc:sqlite:student_budget.db";

    private static final String CREATE_USERS_TABLE = """
            CREATE TABLE IF NOT EXISTS users (
                id       INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT    NOT NULL UNIQUE,
                password TEXT    NOT NULL
            );
            """;

    private static final String CREATE_TRANSACTIONS_TABLE = """
            CREATE TABLE IF NOT EXISTS transactions (
                id       INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id  INTEGER NOT NULL,
                amount   REAL    NOT NULL,
                category TEXT    NOT NULL,
                date     TEXT    NOT NULL,
                type     TEXT    NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
                FOREIGN KEY (user_id) REFERENCES users (id)
                    ON DELETE CASCADE
            );
            """;

    // ---------------------------------------------------------------------------
    //  Singleton Instance
    // ---------------------------------------------------------------------------

    private static DatabaseHelper instance;

    /**
     * Returns the singleton {@code DatabaseHelper} instance, creating it
     * (and initialising the schema) on first access.
     */
    public static synchronized DatabaseHelper getInstance() {
        if (instance == null) {
            instance = new DatabaseHelper();
        }
        return instance;
    }

    // ---------------------------------------------------------------------------
    //  Constructor & Initialisation
    // ---------------------------------------------------------------------------

    private DatabaseHelper() {
        initialiseDatabase();
    }

    /**
     * Opens a connection and creates the required tables if they do not exist.
     * Foreign key enforcement is explicitly enabled for SQLite.
     */
    private void initialiseDatabase() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            // SQLite requires explicit FK enforcement per connection
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute(CREATE_USERS_TABLE);
            stmt.execute(CREATE_TRANSACTIONS_TABLE);

            System.out.println("[DatabaseHelper] Schema initialised successfully.");
        } catch (SQLException e) {
            System.err.println("[DatabaseHelper] Failed to initialise database: " + e.getMessage());
            throw new RuntimeException("Database initialisation failed", e);
        }
    }

    /**
     * Returns a new {@link Connection} to the SQLite database.
     */
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    // =========================================================================
    //  USER OPERATIONS
    // =========================================================================

    /**
     * Registers a new user.
     *
     * @param username the chosen username (must be unique)
     * @param password the user's password
     * @return {@code true} if the user was created successfully
     */
    public boolean registerUser(String username, String password) {
        String sql = "INSERT INTO users (username, password) VALUES (?, ?);";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, password);
            ps.executeUpdate();
            return true;

        } catch (SQLException e) {
            // UNIQUE constraint violation → username already taken
            System.err.println("[DatabaseHelper] registerUser failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Validates credentials and returns the user's ID.
     *
     * @param username the username
     * @param password the password
     * @return the user ID if credentials match, or {@code -1} otherwise
     */
    public int authenticateUser(String username, String password) {
        String sql = "SELECT id FROM users WHERE username = ? AND password = ?;";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, password);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseHelper] authenticateUser failed: " + e.getMessage());
        }

        return -1;
    }

    /**
     * Checks whether a username is already registered.
     *
     * @param username the username to check
     * @return {@code true} if the username exists
     */
    public boolean usernameExists(String username) {
        String sql = "SELECT 1 FROM users WHERE username = ?;";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseHelper] usernameExists failed: " + e.getMessage());
        }

        return false;
    }

    // =========================================================================
    //  TRANSACTION OPERATIONS
    // =========================================================================

    /**
     * Inserts a new financial transaction.
     *
     * @param userId   the owning user's ID
     * @param amount   the monetary amount (positive value)
     * @param category a category label (e.g. "Food", "Rent", "Salary")
     * @param date     the transaction date
     * @param type     either {@code "INCOME"} or {@code "EXPENSE"}
     * @return {@code true} if the transaction was inserted successfully
     */
    public boolean addTransaction(int userId, double amount, String category,
                                  LocalDate date, String type) {
        String sql = """
                INSERT INTO transactions (user_id, amount, category, date, type)
                VALUES (?, ?, ?, ?, ?);
                """;

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setDouble(2, amount);
            ps.setString(3, category);
            ps.setString(4, date.toString());   // ISO-8601 (yyyy-MM-dd)
            ps.setString(5, type);
            ps.executeUpdate();
            return true;

        } catch (SQLException e) {
            System.err.println("[DatabaseHelper] addTransaction failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves every transaction belonging to a given user, ordered newest-first.
     *
     * @param userId the user's ID
     * @return an unmodifiable list of {@code String[]} rows, each containing
     *         {@code [id, amount, category, date, type]}
     */
    public List<String[]> getTransactionsByUser(int userId) {
        String sql = """
                SELECT id, amount, category, date, type
                FROM transactions
                WHERE user_id = ?
                ORDER BY date DESC;
                """;

        List<String[]> results = new ArrayList<>();

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new String[]{
                            String.valueOf(rs.getInt("id")),
                            String.valueOf(rs.getDouble("amount")),
                            rs.getString("category"),
                            rs.getString("date"),
                            rs.getString("type")
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseHelper] getTransactionsByUser failed: " + e.getMessage());
        }

        return List.copyOf(results);
    }

    /**
     * Updates an existing transaction.
     *
     * @param transactionId the transaction's primary key
     * @param amount        new amount
     * @param category      new category
     * @param date          new date
     * @param type          new type ({@code "INCOME"} or {@code "EXPENSE"})
     * @return {@code true} if exactly one row was updated
     */
    public boolean updateTransaction(int transactionId, double amount,
                                     String category, LocalDate date, String type) {
        String sql = """
                UPDATE transactions
                SET amount = ?, category = ?, date = ?, type = ?
                WHERE id = ?;
                """;

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDouble(1, amount);
            ps.setString(2, category);
            ps.setString(3, date.toString());
            ps.setString(4, type);
            ps.setInt(5, transactionId);

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.err.println("[DatabaseHelper] updateTransaction failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Deletes a transaction by its primary key.
     *
     * @param transactionId the transaction's ID
     * @return {@code true} if exactly one row was deleted
     */
    public boolean deleteTransaction(int transactionId) {
        String sql = "DELETE FROM transactions WHERE id = ?;";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, transactionId);
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.err.println("[DatabaseHelper] deleteTransaction failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Returns the sum of all transaction amounts of a given type for a user.
     *
     * @param userId the user's ID
     * @param type   {@code "INCOME"} or {@code "EXPENSE"}
     * @return the total amount, or {@code 0.0} if none found
     */
    public double getTotalByType(int userId, String type) {
        String sql = """
                SELECT COALESCE(SUM(amount), 0) AS total
                FROM transactions
                WHERE user_id = ? AND type = ?;
                """;

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setString(2, type);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total");
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseHelper] getTotalByType failed: " + e.getMessage());
        }

        return 0.0;
    }

    /**
     * Retrieves transactions for a user within a date range (inclusive).
     *
     * @param userId the user's ID
     * @param from   start date (inclusive)
     * @param to     end date (inclusive)
     * @return a list of matching {@code String[]} rows
     */
    public List<String[]> getTransactionsByDateRange(int userId,
                                                     LocalDate from, LocalDate to) {
        String sql = """
                SELECT id, amount, category, date, type
                FROM transactions
                WHERE user_id = ? AND date BETWEEN ? AND ?
                ORDER BY date DESC;
                """;

        List<String[]> results = new ArrayList<>();

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setString(2, from.toString());
            ps.setString(3, to.toString());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new String[]{
                            String.valueOf(rs.getInt("id")),
                            String.valueOf(rs.getDouble("amount")),
                            rs.getString("category"),
                            rs.getString("date"),
                            rs.getString("type")
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseHelper] getTransactionsByDateRange failed: " + e.getMessage());
        }

        return List.copyOf(results);
    }
}
