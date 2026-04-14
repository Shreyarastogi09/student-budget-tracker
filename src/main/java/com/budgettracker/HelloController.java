package com.budgettracker;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controller for the authentication view (hello-view.fxml).
 * Handles toggling between Login and Registration modes
 * and delegates credential operations to {@link DatabaseHelper}.
 */
public class HelloController {

    // ---------------------------------------------------------------------------
    //  FXML-injected controls
    // ---------------------------------------------------------------------------

    @FXML private Label formTitle;
    @FXML private Label formSubtitle;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private VBox confirmPasswordContainer;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Button actionButton;
    @FXML private Label statusLabel;
    @FXML private Label toggleText;
    @FXML private Hyperlink toggleLink;

    // ---------------------------------------------------------------------------
    //  State
    // ---------------------------------------------------------------------------

    private boolean isLoginMode = true;
    private final DatabaseHelper db = DatabaseHelper.getInstance();

    // ---------------------------------------------------------------------------
    //  Lifecycle
    // ---------------------------------------------------------------------------

    @FXML
    public void initialize() {
        statusLabel.setText("");
        // Start in login mode (confirm-password hidden by default via FXML)
    }

    // ---------------------------------------------------------------------------
    //  Action Handler
    // ---------------------------------------------------------------------------

    /**
     * Invoked when the primary action button ("Sign In" / "Create Account") is clicked.
     */
    @FXML
    private void onActionButtonClick() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        // --- Basic validation ---
        if (username.isEmpty() || password.isEmpty()) {
            showStatus("Please fill in all required fields.", true);
            return;
        }

        if (username.length() < 3) {
            showStatus("Username must be at least 3 characters.", true);
            return;
        }

        if (isLoginMode) {
            performLogin(username, password);
        } else {
            performRegistration(username, password);
        }
    }

    // ---------------------------------------------------------------------------
    //  Login
    // ---------------------------------------------------------------------------

    private void performLogin(String username, String password) {
        int userId = db.authenticateUser(username, password);

        if (userId != -1) {
            navigateToDashboard(userId, username);
        } else {
            showStatus("Invalid username or password.", true);
        }
    }

    /**
     * Loads the dashboard view and passes the authenticated user's data.
     */
    private void navigateToDashboard(int userId, String username) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    HelloApplication.class.getResource("dashboard-view.fxml")
            );
            Parent dashboardRoot = loader.load();
            DashboardController dashboardController = loader.getController();
            dashboardController.initializeUser(userId, username);

            Stage stage = (Stage) actionButton.getScene().getWindow();
            Scene scene = new Scene(dashboardRoot, 1200, 760);
            stage.setScene(scene);
            stage.setTitle("Student Budget Tracker \u2014 Dashboard");
            stage.setResizable(true);
            stage.show();
        } catch (IOException e) {
            showStatus("Failed to load dashboard.", true);
            e.printStackTrace();
        }
    }

    // ---------------------------------------------------------------------------
    //  Registration
    // ---------------------------------------------------------------------------

    private void performRegistration(String username, String password) {
        String confirmPassword = confirmPasswordField.getText();

        if (password.length() < 6) {
            showStatus("Password must be at least 6 characters.", true);
            return;
        }

        if (!password.equals(confirmPassword)) {
            showStatus("Passwords do not match.", true);
            return;
        }

        if (db.usernameExists(username)) {
            showStatus("That username is already taken.", true);
            return;
        }

        if (db.registerUser(username, password)) {
            showStatus("✓  Account created!  You can now sign in.", false);
            switchToLoginMode();
            usernameField.setText(username);   // pre-fill for convenience
        } else {
            showStatus("Registration failed. Please try again.", true);
        }
    }

    // ---------------------------------------------------------------------------
    //  Mode Toggle
    // ---------------------------------------------------------------------------

    /**
     * Invoked when the "Register" / "Sign In" hyperlink is clicked.
     */
    @FXML
    private void onToggleMode() {
        if (isLoginMode) {
            switchToRegisterMode();
        } else {
            switchToLoginMode();
        }
    }

    private void switchToLoginMode() {
        isLoginMode = true;
        formTitle.setText("Welcome Back");
        formSubtitle.setText("Sign in to your account");
        actionButton.setText("Sign In");
        toggleText.setText("Don't have an account?");
        toggleLink.setText("Register");
        confirmPasswordContainer.setManaged(false);
        confirmPasswordContainer.setVisible(false);
        confirmPasswordField.clear();
        clearStatus();
    }

    private void switchToRegisterMode() {
        isLoginMode = false;
        formTitle.setText("Create Account");
        formSubtitle.setText("Register a new account to get started");
        actionButton.setText("Create Account");
        toggleText.setText("Already have an account?");
        toggleLink.setText("Sign In");
        confirmPasswordContainer.setManaged(true);
        confirmPasswordContainer.setVisible(true);
        clearStatus();
    }

    // ---------------------------------------------------------------------------
    //  Helpers
    // ---------------------------------------------------------------------------

    private void showStatus(String message, boolean isError) {
        statusLabel.setText(message);
        statusLabel.getStyleClass().removeAll("status-error", "status-success");
        statusLabel.getStyleClass().add(isError ? "status-error" : "status-success");
    }

    private void clearStatus() {
        statusLabel.setText("");
        statusLabel.getStyleClass().removeAll("status-error", "status-success");
    }
}
