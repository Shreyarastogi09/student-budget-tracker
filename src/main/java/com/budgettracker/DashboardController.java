package com.budgettracker;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for the main dashboard view (dashboard-view.fxml).
 * <p>
 * Manages summary cards, the spending-by-category {@link PieChart},
 * the recent-transactions {@link TableView}, and the "add transaction" form.
 * </p>
 */
public class DashboardController {

    // =========================================================================
    //  FXML-Injected Controls
    // =========================================================================

    // --- Sidebar ---
    @FXML private Label userDisplayName;

    // --- Summary cards ---
    @FXML private Label totalIncomeLabel;
    @FXML private Label totalExpenseLabel;
    @FXML private Label balanceLabel;

    // --- Pie chart ---
    @FXML private PieChart spendingChart;

    // --- Transaction table ---
    @FXML private TableView<Transaction>            transactionTable;
    @FXML private TableColumn<Transaction, Number>  colId;
    @FXML private TableColumn<Transaction, Number>  colAmount;
    @FXML private TableColumn<Transaction, String>  colCategory;
    @FXML private TableColumn<Transaction, String>  colDate;
    @FXML private TableColumn<Transaction, String>  colType;

    // --- Add-transaction form ---
    @FXML private TextField        amountField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private DatePicker       datePicker;
    @FXML private ComboBox<String> typeCombo;
    @FXML private Label            formStatusLabel;

    // =========================================================================
    //  State
    // =========================================================================

    private int currentUserId;
    private final DatabaseHelper db = DatabaseHelper.getInstance();
    private final ObservableList<Transaction> transactionList =
            FXCollections.observableArrayList();

    // =========================================================================
    //  Public API (called by HelloController after login)
    // =========================================================================

    /**
     * Initialises the dashboard for the authenticated user.
     *
     * @param userId   the logged-in user's primary key
     * @param username the display name shown in the sidebar
     */
    public void initializeUser(int userId, String username) {
        this.currentUserId = userId;
        userDisplayName.setText(username);
        refreshDashboard();
    }

    // =========================================================================
    //  Lifecycle
    // =========================================================================

    @FXML
    public void initialize() {
        // --- Table columns ---
        colId.setCellValueFactory(cell -> cell.getValue().idProperty());
        colAmount.setCellValueFactory(cell -> cell.getValue().amountProperty());
        colCategory.setCellValueFactory(cell -> cell.getValue().categoryProperty());
        colDate.setCellValueFactory(cell -> cell.getValue().dateProperty());
        colType.setCellValueFactory(cell -> cell.getValue().typeProperty());

        // Currency formatting for the Amount column
        colAmount.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null
                        ? null
                        : String.format("$%.2f", item.doubleValue()));
            }
        });

        // Colour-coded Type column (green = INCOME, red = EXPENSE)
        colType.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("INCOME".equals(item)
                            ? "-fx-text-fill: #2e7d32; -fx-font-weight: bold;"
                            : "-fx-text-fill: #e53935; -fx-font-weight: bold;");
                }
            }
        });

        transactionTable.setItems(transactionList);

        // --- ComboBoxes ---
        categoryCombo.setItems(FXCollections.observableArrayList(
                "Food", "Transport", "Entertainment", "Education",
                "Rent", "Utilities", "Salary", "Freelance", "Other"
        ));

        typeCombo.setItems(FXCollections.observableArrayList("INCOME", "EXPENSE"));
        typeCombo.setValue("EXPENSE");

        // --- DatePicker default ---
        datePicker.setValue(LocalDate.now());

        // --- Status ---
        formStatusLabel.setText("");
    }

    // =========================================================================
    //  Add Transaction
    // =========================================================================

    @FXML
    private void onAddTransaction() {
        String amountText = amountField.getText().trim();
        String category   = categoryCombo.getValue();
        LocalDate date    = datePicker.getValue();
        String type       = typeCombo.getValue();

        // --- Validation ---
        if (amountText.isEmpty() || category == null || date == null || type == null) {
            showFormStatus("Please fill in all fields.", true);
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount <= 0) throw new NumberFormatException("non-positive");
        } catch (NumberFormatException e) {
            showFormStatus("Enter a valid positive amount.", true);
            return;
        }

        // --- Persist ---
        if (db.addTransaction(currentUserId, amount, category, date, type)) {
            showFormStatus("✓  Transaction added successfully.", false);
            amountField.clear();
            categoryCombo.setValue(null);
            datePicker.setValue(LocalDate.now());
            refreshDashboard();
        } else {
            showFormStatus("Failed to add transaction.", true);
        }
    }

    // =========================================================================
    //  Delete Transaction
    // =========================================================================

    @FXML
    private void onDeleteTransaction() {
        Transaction selected = transactionTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showFormStatus("Select a transaction to delete.", true);
            return;
        }

        if (db.deleteTransaction(selected.getId())) {
            showFormStatus("✓  Transaction deleted.", false);
            refreshDashboard();
        } else {
            showFormStatus("Failed to delete transaction.", true);
        }
    }

    // =========================================================================
    //  Logout
    // =========================================================================

    @FXML
    private void onLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    HelloApplication.class.getResource("hello-view.fxml")
            );
            Parent loginRoot = loader.load();

            Stage stage = (Stage) userDisplayName.getScene().getWindow();
            Scene scene = new Scene(loginRoot, 920, 600);
            stage.setScene(scene);
            stage.setTitle("Student Budget Tracker");
            stage.setResizable(false);
            stage.show();
        } catch (IOException e) {
            System.err.println("[Dashboard] Failed to load login view: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // =========================================================================
    //  Private Helpers
    // =========================================================================

    /** Reloads transactions, recalculates summaries, and rebuilds the chart. */
    private void refreshDashboard() {
        loadTransactions();
        updateSummaryCards();
        updateChart();
    }

    private void loadTransactions() {
        transactionList.clear();
        List<String[]> rows = db.getTransactionsByUser(currentUserId);
        for (String[] row : rows) {
            transactionList.add(new Transaction(
                    Integer.parseInt(row[0]),
                    Double.parseDouble(row[1]),
                    row[2],
                    row[3],
                    row[4]
            ));
        }
    }

    private void updateSummaryCards() {
        double income  = db.getTotalByType(currentUserId, "INCOME");
        double expense = db.getTotalByType(currentUserId, "EXPENSE");
        double balance = income - expense;

        totalIncomeLabel.setText(String.format("$%.2f", income));
        totalExpenseLabel.setText(String.format("$%.2f", expense));
        balanceLabel.setText(String.format("$%.2f", balance));

        // Dynamic colour for balance
        balanceLabel.getStyleClass().removeAll("income-value", "expense-value", "balance-value");
        balanceLabel.getStyleClass().add(balance >= 0 ? "balance-value" : "expense-value");
    }

    private void updateChart() {
        Map<String, Double> categoryTotals = new LinkedHashMap<>();
        for (Transaction t : transactionList) {
            if ("EXPENSE".equals(t.getType())) {
                categoryTotals.merge(t.getCategory(), t.getAmount(), Double::sum);
            }
        }

        ObservableList<PieChart.Data> chartData = FXCollections.observableArrayList();
        categoryTotals.forEach((cat, total) ->
                chartData.add(new PieChart.Data(
                        String.format("%s ($%.0f)", cat, total), total)));

        spendingChart.setData(chartData);
        spendingChart.setTitle(chartData.isEmpty() ? "No expense data yet" : "");
        spendingChart.setLabelsVisible(true);
        spendingChart.setLegendVisible(true);
    }

    private void showFormStatus(String message, boolean isError) {
        formStatusLabel.setText(message);
        formStatusLabel.getStyleClass().removeAll("status-error", "status-success");
        formStatusLabel.getStyleClass().add(isError ? "status-error" : "status-success");
    }
}
