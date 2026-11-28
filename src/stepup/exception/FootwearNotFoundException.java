package stepup.exception;

// Unit V - Checked exception (extends Exception, not RuntimeException).
// Thrown when the cashier enters a product id that does not exist.
public class FootwearNotFoundException extends Exception {
    public FootwearNotFoundException(int productId) {
        super("Footwear with id " + productId + " not found.");
    }
}
