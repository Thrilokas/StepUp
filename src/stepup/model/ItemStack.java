package stepup.model;

// Unit III - Our own stack, built on an array only.
// Used for undo: entering -1 pops the last product added.
public class ItemStack {
    private OrderItem[] items;
    private int top; // -1 means empty

    public ItemStack(int capacity) {
        this.items = new OrderItem[capacity];
        this.top = -1;
    }

    public void push(OrderItem item) {
        if (this.top < this.items.length - 1) {
            this.top++;
            this.items[this.top] = item;
        }
    }

    public OrderItem pop() {
        if (isEmpty()) {
            return null;
        }
        OrderItem item = this.items[this.top];
        this.items[this.top] = null;
        this.top--;
        return item;
    }

    public boolean isEmpty() {
        return this.top == -1;
    }

    public int size() {
        return this.top + 1;
    }

    // How many of this product are already in the stack?
    // Used to stop 8 + 5 = 13 when only 10 are in stock.
    public int getQuantityForProduct(int productId) {
        int total = 0;
        for (int i = 0; i <= this.top; i++) {
            if (this.items[i].getFootwear().getId() == productId) {
                total += this.items[i].getQuantity();
            }
        }
        return total;
    }

    // Return the items in the order they were added (bottom to top).
    public OrderItem[] toArray() {
        OrderItem[] result = new OrderItem[size()];
        for (int i = 0; i < size(); i++) {
            result[i] = this.items[i];
        }
        return result;
    }
}
