package stepup.model;

// Unit IV - Abstract class, extends Person, uses super()
public abstract class Customer extends Person {
    protected boolean isMember;

    public Customer(String name, boolean isMember) {
        super(name); // Unit IV - super() calls Person's constructor
        this.isMember = isMember;
    }

    // Unit IV - Abstract method, overridden differently by Regular and Member
    public abstract double getDiscountRate();

    public boolean isMember() {
        return this.isMember;
    }

    // Unit IV - Final method: subclasses cannot change the welcome message
    public final String getWelcomeMessage() {
        return "Welcome to StepUp, " + this.name + "!";
    }

    @Override
    public String toString() {
        return super.toString() + (this.isMember ? " [Member]" : " [Regular]");
    }
}
