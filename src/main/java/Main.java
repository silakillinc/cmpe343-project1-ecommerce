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
    private static void accountSettings(Console console, UserRepository users, int userId) {
        while (true) {
            System.out.println("\nAccount Settings");
            System.out.println("1. Change first name");
            System.out.println("2. Undo last first name change");
            System.out.println("0. Back");
    
            String choice = console.readLine("Choose an option: ");
            if (choice == null || choice.strip().equals("0")) {
                return;
            }
            if (choice.strip().equals("2")) {
                String confirmation = console.readLine("Undo your last first name change? (y/N): ");
                if (confirmation == null || !confirmation.strip().equalsIgnoreCase("y")) {
                    System.out.println("Undo cancelled.");
                    continue;
                }
            
                try {
                    if (users.undoLastFirstNameChange(userId)) {
                        System.out.println(GREEN + "First name restored." + RESET);
                    } else {
                        System.out.println("There is no first name change to undo.");
                    }
                } catch (SQLException exception) {
                    System.out.println(RED + "Could not undo the change. Please try again." + RESET);
                }
                continue;
            }
            if (!choice.strip().equals("1")) {
                System.out.println("Invalid option.");
                continue;
            }
    
            String newName = console.readLine("New first name (1–50 characters, Enter to cancel): ");
            if (newName == null || newName.isEmpty()) {
                continue;
            }
    
            try {
                if (users.changeFirstName(userId, newName)) {
                    System.out.println(GREEN + "First name updated." + RESET);
                } else {
                    System.out.println("That is already your first name.");
                }
            } catch (IllegalArgumentException exception) {
                System.out.println(RED + exception.getMessage() + RESET);
            } catch (SQLException exception) {
                System.out.println(RED + "Could not update your first name. Please try again." + RESET);
            }
        }
    }
}