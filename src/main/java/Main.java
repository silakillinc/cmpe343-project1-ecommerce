import java.io.Console;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Arrays;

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

    private static void register(Console console, UserRepository users) {
        String username = console.readLine("Username: ");
        String name = console.readLine("First name: ");
        String surname = console.readLine("Last name: ");
        String email = console.readLine("Email: ");
        char[] password = console.readPassword("Account password: ");

        if (password == null) {
            return;
        }

        try {
            if (username == null || name == null || surname == null || email == null
                    || username.isBlank() || name.isBlank() || surname.isBlank()
                    || email.isBlank() || password.length == 0) {
                System.out.println("All fields are required.");
                return;
            }

            String passwordHash = PasswordHasher.hash(password);
            users.createUser(username.strip(), passwordHash, name.strip(),
                    surname.strip(), email.strip());
            System.out.println(GREEN + "Registration successful." + RESET);
        } catch (GeneralSecurityException exception) {
            System.out.println("Could not process the account password.");
        } catch (SQLException exception) {
            System.out.println("Registration failed: " + exception.getMessage());
        } finally {
            Arrays.fill(password, '\0');
        }
    }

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
    System.out.printf("%sLogin successful. Welcome, %s! Role: %s%s%n",
        GREEN, user.username(), user.role(), RESET);
            if ("CUSTOMER".equals(user.role())) {
                customerMenu(console, user.username());
            } else {
                System.out.println("A menu is not available for this role yet.");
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
    private static void customerMenu(Console console, String username) {
        while (true) {
            System.out.printf("%n%sCustomer Menu (%s)%s%n", CYAN, username, RESET);
            System.out.println("0. Logout");
    
            String choice = console.readLine("Choose an option: ");
            if (choice == null || choice.strip().equals("0")) {
                return;
            }
    
            System.out.println("Invalid option.");
        }
    }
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
}