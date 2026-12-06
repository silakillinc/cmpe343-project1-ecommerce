import java.io.Console;

/**
 * Base class of every account in the application.
 * It keeps the information that all roles share. Each role
 * (Customer, Seller, Admin) is a subclass and decides which
 * menu is opened after login by overriding {@link #openMenu}.
 */
public abstract class User {

    private int userId;
    private String username;
    private String name;
    private String surname;

    /**
     * Creates a user with the shared account information.
     *
     * @param userId   id of the user in the database
     * @param username login name
     * @param name     first name
     * @param surname  last name
     */
    public User(int userId, String username, String name, String surname) {
        this.userId = userId;
        this.username = username;
        this.name = name;
        this.surname = surname;
    }

    /**
     * Creates the right subclass for the role stored in the database.
     * The result is returned as a User, so the caller does not need
     * to know which role it is (polymorphism).
     *
     * @param role     "CUSTOMER", "SELLER" or "ADMIN"
     * @param userId   id of the user
     * @param username login name
     * @param name     first name
     * @param surname  last name
     * @return a Customer, Seller or Admin object, or null for an unknown role
     */
    public static User create(String role, int userId, String username, String name, String surname) {
        if (role.equals("CUSTOMER")) {
            return new Customer(userId, username, name, surname);
        } else if (role.equals("SELLER")) {
            return new Seller(userId, username, name, surname);
        } else if (role.equals("ADMIN")) {
            return new Admin(userId, username, name, surname);
        }
        return null;
    }

    /**
     * Returns the name of the role, for example "Customer".
     *
     * @return role name shown on the screen
     */
    public abstract String getRoleName();

    /**
     * Opens the main menu of this role. Every subclass gives its own version.
     *
     * @param console terminal used to read input
     * @param users   repository used for account settings
     */
    public abstract void openMenu(Console console, UserRepository users);

    /**
     * @return true if this user may sell products (overridden by Seller)
     */
    public boolean canSell() {
        return false;
    }

    /**
     * @return first name and last name, for example "Göktuğ Ateş"
     */
    public String getFullName() {
        return name + " " + surname;
    }

    /**
     * @return id of the user in the database
     */
    public int getUserId() {
        return userId;
    }

    /**
     * @return login name of the user
     */
    public String getUsername() {
        return username;
    }
}
