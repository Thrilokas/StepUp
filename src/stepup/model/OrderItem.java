package stepup.model;

// One line on a bill: a footwear item + how many were bought.
public class OrderItem {
    private Footwear footwear;
    private int quantity;

    public OrderItem(Footwear footwear, int quantity) {
        this.footwear = footwear;
        this.quantity = quantity;
    }

    public Footwear getFootwear() {
        return this.footwear;
    }

    // Kept so the item works the same way as a normal product line.
    public Footwear getProduct() {
        return this.footwear;
    }

    public int getQuantity() {
        return this.quantity;
    }

    public double getAmount() {
        return this.footwear.getPrice() * this.quantity;
    }

    @Override
    public String toString() {
        return String.format("%-26s x %-3d  Rs.%.2f",
                this.footwear.getName(), this.quantity, getAmount());
    }
}
