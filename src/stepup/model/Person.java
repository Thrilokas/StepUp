package stepup.model;

// Unit IV - Base class
// Person to abstract Customer to Regular / Member
public class Person {
    protected String name;

    // Unit III - Constructor using 'this'
    public Person(String name) {
        this.name = name;
    }

    public String getName() {
        return this.name;
    }

    // Unit IV - One final method (cannot be overridden by any subclass)
    public final String getStoreName() {
        return "StepUp";
    }

    @Override
    public String toString() {
        return "Name: " + this.name;
    }
}
