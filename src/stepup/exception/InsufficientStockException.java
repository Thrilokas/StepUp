package stepup.exception;

// Unit V - Checked exception (extends Exception, not RuntimeException).
// Thrown when the order asks for more than the available stock.
public class InsufficientStockException extends Exception {
    public InsufficientStockException(String productName, int asked, int available) {
        super("Not enough stock for " + productName
                + ". Asked: " + asked + ", Available: " + available + ".");
    }
}
