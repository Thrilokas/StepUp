package stepup.model;

// Unit IV - Member customer: 10% discount
public class Member extends Customer {

    public Member(String name) {
        super(name, true); // Unit IV - super()
    }

    @Override
    public double getDiscountRate() {
        return 0.10;
    }

    @Override
    public String toString() {
        return super.toString() + " - Discount: 10%";
    }
}
