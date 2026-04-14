package com.budgettracker;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Observable model representing a single financial transaction.
 * Backed by JavaFX properties so it integrates directly with
 * {@link javafx.scene.control.TableView} column bindings.
 */
public class Transaction {

    private final IntegerProperty id;
    private final DoubleProperty amount;
    private final StringProperty category;
    private final StringProperty date;
    private final StringProperty type;

    public Transaction(int id, double amount, String category, String date, String type) {
        this.id       = new SimpleIntegerProperty(id);
        this.amount   = new SimpleDoubleProperty(amount);
        this.category = new SimpleStringProperty(category);
        this.date     = new SimpleStringProperty(date);
        this.type     = new SimpleStringProperty(type);
    }

    // --- Property accessors (required for TableColumn cell-value factories) ---

    public IntegerProperty idProperty()       { return id; }
    public DoubleProperty  amountProperty()   { return amount; }
    public StringProperty  categoryProperty() { return category; }
    public StringProperty  dateProperty()     { return date; }
    public StringProperty  typeProperty()     { return type; }

    // --- Standard getters ---

    public int    getId()       { return id.get(); }
    public double getAmount()   { return amount.get(); }
    public String getCategory() { return category.get(); }
    public String getDate()     { return date.get(); }
    public String getType()     { return type.get(); }
}
