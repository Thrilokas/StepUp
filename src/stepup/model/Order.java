package stepup.model;

// Unit I + III + IV - An order. Implements Billable (Unit IV).
// Billing: Subtotal minus discount plus 12% GST on the discounted amount.
public class Order implements Billable {

    // Unit I - final GST rate
    public static final double GST = 0.12;

    // Unit III - static order counter. SHO1, SHO2, ... Token = same number.
    private static int orderCounter = 0;

    private String orderId;
    private int token;
    private Customer customer;
    private OrderItem[] items; // Unit I - arrays only
    private int itemCount;

    public Order(Customer customer, OrderItem[] items, int itemCount) {
        orderCounter++;
        this.orderId = "SHO" + orderCounter;
        this.token = orderCounter;
        this.customer = customer;
        this.items = items;
        this.itemCount = itemCount;
    }

    public static int getOrderCount() {
        return orderCounter;
    }

    public String getOrderId() {
        return this.orderId;
    }

    public int getToken() {
        return this.token;
    }

    public Customer getCustomer() {
        return this.customer;
    }

    public OrderItem[] getItems() {
        return this.items;
    }

    public int getItemCount() {
        return this.itemCount;
    }

    // Unit II - token & 1 : odd token gives Counter 1, even token gives Counter 2
    public int getCounter() {
        return ((this.token & 1) == 1) ? 1 : 2;
    }

    // Unit III - Recursive subtotal. Adds the last item, then calls itself
    // for the rest. Base case: index < 0 means no items left, return 0.
    public double calculateSubtotalRecursive(int index) {
        if (index < 0) {
            return 0;
        }
        return this.items[index].getAmount() + calculateSubtotalRecursive(index - 1);
    }

    public double getSubtotal() {
        return calculateSubtotalRecursive(this.itemCount - 1);
    }

    public double getDiscountAmount() {
        return getSubtotal() * this.customer.getDiscountRate();
    }

    public double getGstAmount() {
        double afterDiscount = getSubtotal() - getDiscountAmount();
        return afterDiscount * GST;
    }

    // Unit IV - Billable interface method
    @Override
    public double calculateTotal() {
        return getSubtotal() - getDiscountAmount() + getGstAmount();
    }

    // Unit III - Overloaded method 1: add one OrderItem
    public void addItem(OrderItem item) {
        if (this.itemCount < this.items.length) {
            this.items[this.itemCount] = item;
            this.itemCount++;
        }
    }

    // Unit III - Overloaded method 2: same name, different parameters
    public void addItem(Footwear footwear, int quantity) {
        addItem(new OrderItem(footwear, quantity));
    }

    // Unit IV - Billable interface method
    @Override
    public void printBill() {
        printBill(true);
    }

    // Overloaded printBill: with or without the counter line
    public void printBill(boolean showCounter) {
        System.out.println("\n========== StepUp Bill ==========");
        System.out.println("Order ID : " + this.orderId);
        System.out.println("Token No.: " + this.token);
        if (showCounter) {
            System.out.println("Collect boxes at Counter " + getCounter());
        }
        System.out.println("Customer : " + this.customer.getName()
                + (this.customer.isMember() ? " (Member)" : " (Regular)"));
        System.out.println("------------------------------------");
        for (int i = 0; i < this.itemCount; i++) {
            System.out.println(this.items[i].toString());
        }
        System.out.println("------------------------------------");
        System.out.printf("Subtotal : Rs.%.2f%n", getSubtotal());
        System.out.printf("Discount (%.0f%%): -Rs.%.2f%n",
                this.customer.getDiscountRate() * 100, getDiscountAmount());
        System.out.printf("GST (12%%) : +Rs.%.2f%n", getGstAmount());
        System.out.printf("TOTAL    : Rs.%.2f%n", calculateTotal());
        System.out.println("====================================");
    }

    @Override
    public String toString() {
        return this.orderId + " | Token " + this.token + " | "
                + this.customer.getName() + " | Rs." + String.format("%.2f", calculateTotal());
    }
}
