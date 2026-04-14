module com.budgettracker {

    // JavaFX modules
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;

    // SQLite JDBC driver (automatic module)
    requires org.xerial.sqlitejdbc;

    // Java SQL module for JDBC API (Connection, PreparedStatement, etc.)
    requires java.sql;

    // Allow JavaFX reflective access to the application package
    opens com.budgettracker to javafx.fxml, javafx.graphics, javafx.base;

    // Export the main package
    exports com.budgettracker;
}
