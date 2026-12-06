import java.io.Console;

/**
 * A seller: has all customer operations and can also manage
 * his/her own products and see his/her sales.
 */
public class Seller extends Customer {

    /**
     * Creates a seller.
     *
     * @param userId   id of the user in the database
     * @param username login name
     * @param name     first name
     * @param surname  last name
     */
    public Seller(int userId, String username, String name, String surname) {
        super(userId, username, name, surname);
    }

    /**
     * @return "Seller"
     */
    @Override
    public String getRoleName() {
        return "Seller";
    }

    /**
     * @return true, because a seller can sell products
     */
    @Override
    public boolean canSell() {
        return true;
    }

    /**
     * Opens the seller menu (customer menu, product management, sales).
     *
     * @param console terminal used to read input
     * @param users   repository used for account settings
     */
    @Override
    public void openMenu(Console console, UserRepository users) {
        Main.roleMenu(console, users, getUserId(), getFullName(), getRoleName());
    }
}
