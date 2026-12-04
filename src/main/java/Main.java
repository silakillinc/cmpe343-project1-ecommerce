import java.io.Console;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Arrays;

	/** Runs the terminal menus for registration, login, and account settings. */

public class Main {
    private static final String CYAN = "\u001B[36m";
    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String RESET = "\u001B[0m";
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.out.println("Run this application from a terminal.");
            return;
        }
        animate("Starting the E-Commerce Application");
        UserRepository users = new UserRepository();

        while (true) {
            System.out.println("\n" + CYAN + "Welcome to the E-Commerce Application" + RESET);
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("0. Exit");

            String choice = console.readLine("Choose an option: ");
            if (choice == null ) {
                return;
            }
            if (choice.strip().equals("0")) {
                animate("Closing the E-Commerce Application");
                return;
            }

            switch (choice.strip()) {
                case "1" -> login(console, users);
                case "2" -> register(console, users);
                default -> System.out.println("Invalid option.");
            }
        }
    }
    /**
 * Validates registration details and creates a customer account.
 *
 * @param console terminal used to read input
 * @param users repository used to check and save the account
 */
private static void register(Console console, UserRepository users) {
    char[] password = null;

    try {
        String username = console.readLine("Username: ");
        if (username == null) {
            return;
        }
        username = username.strip();
        if (username.isEmpty() || username.codePointCount(0, username.length()) > 30) {
            System.out.println(RED + "Username must contain 1 to 30 characters." + RESET);
            return;
        }
        if (users.findLoginUser(username) != null) {
            System.out.println(RED + "Username is already in use." + RESET);
            return;
        }

        String name = console.readLine("First name: ");
        String surname = console.readLine("Last name: ");
        if (name == null || surname == null) {
            return;
        }
        name = name.strip();
        surname = surname.strip();
        if (name.isEmpty() || surname.isEmpty()
                || name.codePointCount(0, name.length()) > 50
                || surname.codePointCount(0, surname.length()) > 50) {
            System.out.println(RED + "First and last names must each contain 1 to 50 characters." + RESET);
            return;
        }

        String email = console.readLine("Email: ");
        if (email == null) {
            return;
        }
        email = email.strip();
        if (email.length() > 100
                || !email.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+")) {
            System.out.println(RED + "Enter an email like name@example.com (up to 100 characters)." + RESET);
            return;
        }

        password = console.readPassword("Account password: ");
        if (password == null) {
            return;
        }
        if (password.length == 0) {
            System.out.println(RED + "Password cannot be empty." + RESET);
            return;
        }

        users.createUser(username, PasswordHasher.hash(password), name, surname, email);
        System.out.println(GREEN + "Registration successful." + RESET);
    } catch (SQLException exception) {
        if (exception.getErrorCode() == 1062) {
            System.out.println(RED + "Username or email is already in use." + RESET);
        } else {
            System.out.println(RED + "Registration failed. Please try again." + RESET);
        }
    } catch (GeneralSecurityException exception) {
        System.out.println(RED + "Could not process the account password." + RESET);
    } finally {
        if (password != null) {
            Arrays.fill(password, '\0');
        }
    }
}
    

    /**
     * Verifies the supplied credentials and opens the menu for the user's role.
     * @param console terminal used to read input
     * @param users repository used to look up the account
     */

    private static void login(Console console, UserRepository users) {
        String username = console.readLine("Username: ");
        if (username == null || username.isBlank()) {
            return;
        }

        char[] password = console.readPassword("Account password: ");
        if (password == null) {
            return;
        }

        try {
            UserRepository.LoginUser user = users.findLoginUser(username.strip());

            if (user != null && PasswordHasher.matches(password, user.passwordHash())) {
                String fullName = user.name() + " " + user.surname();
                System.out.printf("%sLogin successful. Welcome, %s!%s%n",
                        GREEN, fullName, RESET);

                switch (user.role()) {
                    case "CUSTOMER" -> customerMenu(console, users, user.userId(), fullName, "Logout");
                    case "SELLER" -> roleMenu(console, users, user.userId(), fullName, "Seller");
                    case "ADMIN" -> roleMenu(console, users, user.userId(), fullName, "Admin");
                    default -> System.out.println("Unknown account role.");
                }
            } else {
                System.out.println(RED + "Invalid username or password." + RESET);
            }
        } catch (SQLException | GeneralSecurityException exception) {
            System.out.println("Could not complete login.");
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    /**
     * Shows the shared customer menu until the user leaves it.
     * @param console terminal used to read menu choices
     * @param users repository used for account settings
     * @param userId ID of the signed-in user
     * @param fullName name displayed in the menu heading
     * @param exitLabel label for the option that leaves this menu
     */

    private static void customerMenu(Console console, UserRepository users, int userId,
        String fullName, String exitLabel) {
        while (true) {
        System.out.printf("%n%sCustomer Menu (%s)%s%n", CYAN, fullName, RESET);
        System.out.println("1. Account Settings");
        System.out.println("0. " + exitLabel);

        String choice = console.readLine("Choose an option: ");
        if (choice == null || choice.strip().equals("0")) {
        return;
        }

        switch (choice.strip()) {
        case "1" -> accountSettings(console, users, userId);
        default -> System.out.println("Invalid option.");
        }
        }
        }

        /**
     * Prints a message followed by an animated sequence of dots.
     * @param message startup or shutdown message
     */

    private static void animate(String message) {
        System.out.print(message);
        for (int step = 0; step < 3; step++) {
            System.out.print(".");
            System.out.flush();
            try {
                Thread.sleep(200);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        System.out.println();
    }

    /**
     * Shows the seller or admin menu and provides access to the shared customer menu.
     * @param console terminal used to read menu choices
     * @param users repository used for account settings
     * @param userId ID of the signed-in user
     * @param fullName name displayed in the menu heading
     * @param roleLabel role displayed in the menu heading
     */

    private static void roleMenu(Console console,UserRepository users, int userId,
        String fullName, String roleLabel) {
        while (true) {
            System.out.printf("%n%s%s Menu (%s)%s%n", CYAN, roleLabel, fullName, RESET);
            System.out.println("1. Customer Menu");
            System.out.println("0. Logout");
    
            String choice = console.readLine("Choose an option: ");
            if (choice == null || choice.strip().equals("0")) {
                return;
            }
    
            switch (choice.strip()) {
                case "1" -> customerMenu(console, users, userId, fullName, "Back");
                default -> System.out.println("Invalid option.");
            }
        }
    }

    /**
     * Lets the signed-in user update profile fields or confirm an undo.
     * @param console terminal used to read menu choices and profile values
     * @param users repository used to update or restore profile values
     * @param userId ID of the signed-in user
     */

    private static void accountSettings(Console console, UserRepository users, int userId) {
        while (true) {
            System.out.println("\nAccount Settings");
            System.out.println("1. Change first name");
            System.out.println("2. Change last name");
            System.out.println("3. Change email");
            System.out.println("4. Undo last first name change");
            System.out.println("5. Undo last last name change");
            System.out.println("6. Undo last email change");
            System.out.println("0. Back");
    
            String input = console.readLine("Choose an option: ");
            if (input == null || input.strip().equals("0")) {
                return;
            }
    
            String choice = input.strip();
            UserRepository.AccountField field = switch (choice) {
                case "1", "4" -> UserRepository.AccountField.FIRST_NAME;
                case "2", "5" -> UserRepository.AccountField.LAST_NAME;
                case "3", "6" -> UserRepository.AccountField.EMAIL;
                default -> null;
            };
    
            if (field == null) {
                System.out.println("Invalid option.");
                continue;
            }
    
            try {
                switch (choice) {
                    case "1", "2", "3" -> {
                        String value = console.readLine("New %s (Enter to cancel): ", field.label);
                        if (value == null || value.isEmpty()) {
                            continue;
                        }
                        if (users.changeAccountField(userId, field, value)) {
                            System.out.println(GREEN + field.label + " updated." + RESET);
                        } else {
                            System.out.println("That is already the current value.");
                        }
                    }
                    case "4", "5", "6" -> {
                        String answer = console.readLine("Undo the latest change to %s? (y/N): ", field.label);
                        if (answer == null || !answer.strip().equalsIgnoreCase("y")) {
                            System.out.println("Undo cancelled.");
                            continue;
                        }
                        if (users.undoLastAccountChange(userId, field)) {
                            System.out.println(GREEN + field.label + " restored." + RESET);
                        } else {
                            System.out.println("There is no change to undo for this field.");
                        }
                    }
                }
            } catch (IllegalArgumentException exception) {
                System.out.println(RED + exception.getMessage() + RESET);
            } catch (java.sql.SQLIntegrityConstraintViolationException exception) {
                System.out.println(RED + "That value may already be in use. No change was saved." + RESET);
            } catch (SQLException exception) {
                System.out.println(RED + "Could not save the change. Please try again." + RESET);
            }
        }
    }
}