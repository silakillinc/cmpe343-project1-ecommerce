import java.io.Console;

/**
 * An administrator: has all customer operations and can also
 * evaluate seller applications, view all users and products,
 * see system statistics and undo his/her own actions.
 */
public class Admin extends Customer {

    /**
     * Creates an administrator.
     *
     * @param userId   id of the user in the database
     * @param username login name
     * @param name     first name
     * @param surname  last name
     */
    public Admin(int userId, String username, String name, String surname) {
        super(userId, username, name, surname);
    }

    /**
     * @return "Admin"
     */
    @Override
    public String getRoleName() {
        return "Admin";
    }

    /**
     * Opens the admin menu. Its first option opens the customer menu.
     *
     * @param console terminal used to read input
     * @param users   repository used for account settings
     */
    @Override
    public void openMenu(Console console, UserRepository users) {
        AdminRatingMenus.showAdmin(console, getUserId(), getFullName(),
                () -> Main.customerMenu(console, users, getUserId(), getFullName(), "Back"));
    }
}
