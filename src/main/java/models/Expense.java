package models;

public class Expense {
    private int id;
    private Category category;
    private double value;
    private String createdAt;

    public Expense(int id, Category category, double value, String createdAt) {
        this.id = id;
        this.category = category;
        this.value = value;
        this.createdAt = createdAt;
    }

    public Expense(Category category, double value, String createdAt) {
        this.category = category;
        this.value = value;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }
    public void setId(int id) {
        this.id = id;
    }
    public Category getCategory() {
        return category;
    }
    public void setCategory(Category category) {
        this.category = category;
    }
    public double getValue() {
        return value;
    }
    public void setValue(double value) {
        this.value = value;
    }
    public String getCreatedAt() {
        return createdAt;
    }
    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "ID: " + id + " | Categoria: " + category.getLabel() + " | Valor: R$" + value + " | Data: " + createdAt;
    }
}
