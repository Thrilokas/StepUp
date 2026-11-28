package stepup.model;

// Unit I - Footwear, stored in a Footwear[] array. Uses int, double, String, boolean.
public class Footwear {
    private int id;
    private String name;
    private String category;
    private double price;
    private int stock;

    // Unit III - Constructor using 'this'
    public Footwear(int id, String name, String category, double price, int stock) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.stock = stock;
    }

    public int getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public String getCategory() {
        return this.category;
    }

    public double getPrice() {
        return this.price;
    }

    public int getStock() {
        return this.stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    // Unit I - boolean
    public boolean isLowStock() {
        return this.stock < 10;
    }

    // Unit II - ?: operator. LOW if stock < 10, else OK.
    public String getStatus() {
        return (this.stock < 10) ? "LOW" : "OK";
    }

    @Override
    public String toString() {
        return String.format("%-6d %-26s %-12s Rs.%-8.2f %-6d %s",
                this.id, this.name, this.category, this.price, this.stock, getStatus());
    }
}
