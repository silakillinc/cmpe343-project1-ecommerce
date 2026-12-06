import java.io.Console;

/**
 * A customer: can browse products, use the cart, order, rate products
 * and change account settings. Seller and Admin extend this class,
 * because they can also do everything a customer can do.
 */
public class Customer extends User {

    /**
     * Creates a customer.
     *
     * @param userId   id of the user in the database
     * @param username login name
     * @param name     first name
     * @param surname  last name
     */
    public Customer(int userId, String username, String name, String surname) {
        super(userId, username, name, surname);
    }

    /**
     * @return "Customer"
     */
    @Override
    public String getRoleName() {
        return "Customer";
    }

    /**
     * Opens the customer menu.
     *
     * @param console terminal used to read input
     * @param users   repository used for account settings
     */
    @Override
    public void openMenu(Console console, UserRepository users) {
        Main.customerMenu(console, users, getUserId(), getFullName(), "Logout");
    }
}
