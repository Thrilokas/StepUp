package stepup.model;

// Unit IV - Regular customer: 0% discount
public class Regular extends Customer {

    public Regular(String name) {
        super(name, false); // Unit IV - super()
    }

    @Override
    public double getDiscountRate() {
        return 0.0;
    }

    @Override
    public String toString() {
        return super.toString() + " - Discount: 0%";
    }
}
