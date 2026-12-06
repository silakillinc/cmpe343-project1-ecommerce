import java.io.Console;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Arrays;
import java.math.BigDecimal;
import com.ecommerce.ui.ProductCatalogMenu;
import com.ecommerce.ui.SellerProductMenu;
import com.ecommerce.ui.SellerSalesMenu;

import java.util.NoSuchElementException;

	/** Runs the terminal menus for registration, login, and account settings. */

public class Main {
    private static final String CYAN = "\u001B[36m";
    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RESET = "\u001B[0m";
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            printError("Run this application from a terminal.");
            return;
        }
        showStartupAnimation();
        UserRepository users = new UserRepository();

        while (true) {
            System.out.println("\n" + CYAN + "Welcome to the E-Commerce Application" + RESET);
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("0. Exit");

            String choice = console.readLine("Choose an option: ");
            if (choice == null) {
                showShutdownAnimation();
                return;
            }
            if (choice.strip().equals("0")) {
                showShutdownAnimation();
                return;
            }

            switch (choice.strip()) {
                case "1" -> login(console, users);
                case "2" -> register(console, users);
                default -> printError("Invalid option.");
            }
        }
    }
    /**
     * Asks for the registration details one by one and creates a customer account.
     * If a value is wrong, an error is shown and only that field is asked again.
     * Pressing Enter on an empty line cancels the registration.
     *
     * @param console terminal used to read input
     * @param users repository used to check and save the account
     */
    private static void register(Console console, UserRepository users) {
        char[] password = null;
        printInfo("Register a new account (press Enter on an empty line to cancel).");

        try {
            // 1) username: 1-30 characters and not used before
            String username;
            while (true) {
                username = console.readLine("Username (1-30 characters): ");
                if (username == null || username.isBlank()) {
                    printInfo("Registration cancelled.");
                    return;
                }
                username = username.strip();
                if (username.codePointCount(0, username.length()) > 30) {
                    printError("Username must contain 1 to 30 characters.");
                } else if (users.findLoginUser(username) != null) {
                    printError("Username is already in use. Please choose another one.");
                } else {
                    break;
                }
            }

            // 2) first name and 3) last name: 1-50 characters
            String name = readName(console, "First name (1-50 characters): ");
            if (name == null) {
                printInfo("Registration cancelled.");
                return;
            }
            String surname = readName(console, "Last name (1-50 characters): ");
            if (surname == null) {
                printInfo("Registration cancelled.");
                return;
            }

            // 4) email: must look like name@example.com
            String email;
            while (true) {
                email = console.readLine("Email (e.g. name@example.com): ");
                if (email == null || email.isBlank()) {
                    printInfo("Registration cancelled.");
                    return;
                }
                email = email.strip();
                if (email.length() <= 100
                        && email.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+")) {
                    break;
                }
                printError("Invalid email. Enter an email like name@example.com (up to 100 characters).");
            }

            // 5) password: at least 4 characters, typed twice
            while (true) {
                password = console.readPassword("Account password (at least 4 characters): ");
                if (password == null || password.length == 0) {
                    printInfo("Registration cancelled.");
                    return;
                }
                if (password.length < 4) {
                    printError("Password must contain at least 4 characters.");
                    Arrays.fill(password, '\0');
                    continue;
                }
                char[] again = console.readPassword("Repeat the password: ");
                boolean same = again != null && Arrays.equals(password, again);
                if (again != null) {
                    Arrays.fill(again, '\0');
                }
                if (same) {
                    break;
                }
                printError("Passwords do not match. Please try again.");
                Arrays.fill(password, '\0');
            }

            users.createUser(username, PasswordHasher.hash(password), name, surname, email);
            printSuccess("Registration successful. You can now log in as " + username + ".");
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                printError("Username or email is already in use.");
            } else {
                printError("Registration failed. Please make sure the MySQL server is running.");
            }
        } catch (GeneralSecurityException exception) {
            printError("Could not process the account password.");
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    /**
     * Reads a first or last name until it has 1 to 50 characters.
     *
     * @param console terminal used to read input
     * @param prompt text shown to the user
     * @return the name, or null if the user pressed Enter to cancel
     */
    private static String readName(Console console, String prompt) {
        while (true) {
            String value = console.readLine(prompt);
            if (value == null || value.isBlank()) {
                return null;
            }
            value = value.strip();
            if (value.codePointCount(0, value.length()) <= 50) {
                return value;
            }
            printError("Name must contain 1 to 50 characters.");
        }
    }

    /**
     * Verifies the supplied credentials and opens the menu for the user's role.
     * After a wrong username or password the user can try again.
     * @param console terminal used to read input
     * @param users repository used to look up the account
     */

    private static void login(Console console, UserRepository users) {
        while (true) {
            String username = console.readLine("Username (Enter to go back): ");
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
                        case "ADMIN" -> {
                            AdminRatingMenus.showAdmin(console, user.userId(), fullName,
                                    () -> customerMenu(console, users, user.userId(), fullName, "Back"));
                        }
                        default -> printError("Unknown account role.");
                    }
                    return;
                }
                printError("Invalid username or password. Please try again.");
            } catch (SQLException exception) {
                printError("Could not connect to the database. Please make sure the MySQL server is running.");
                return;
            } catch (GeneralSecurityException exception) {
                printError("Could not check the password.");
                return;
            } finally {
                Arrays.fill(password, '\0');
            }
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
        System.out.println(CYAN + "1." + RESET + " Account Settings");
        System.out.println(CYAN + "2." + RESET + " Browse products and add to cart");
        System.out.println(CYAN + "3." + RESET + " View cart");
        System.out.println(CYAN + "4." + RESET + " Remove product from cart");
        System.out.println(CYAN + "5." + RESET + " Checkout (Cash on Delivery)");
        System.out.println(CYAN + "6." + RESET + " Order history");
        System.out.println(CYAN + "7." + RESET + " Claim order reward");
        System.out.println(CYAN + "8." + RESET + " Apply to become a seller");
        System.out.println(CYAN + "9." + RESET + " Rate a purchased product");
        System.out.println(CYAN + "0." + RESET + " " + exitLabel);

        String choice = console.readLine("Choose an option: ");
        if (choice == null || choice.strip().equals("0")) {
        return;
        }

        switch (choice.strip()) {
        case "1" -> accountSettings(console, users, userId);
        case "2" -> showCatalog(console, userId);
        case "3" -> viewCart(userId);
        case "4" -> removeProductFromCart(console, userId);
        case "5" -> checkout(console, userId);
        case "6" -> showOrderHistory(userId);
        case "7" -> claimOrderReward(console, userId);
        case "8" -> AdminRatingMenus.applyForSeller(userId);
        case "9" -> AdminRatingMenus.rateProduct(console, userId);
        default -> printError("Invalid option.");
        }
        }
        }

    /** Width of the animation area in characters. */
    private static final int SCREEN_WIDTH = 64;

    /** Lines of the "E-Shop" logo. */
    private static final String[] LOGO = {
        "  _____            ____   _                  ",
        " | ____|          / ___| | |__    ___   _ __  ",
        " |  _|    _____   \\___ \\ | '_ \\  / _ \\ | '_ \\ ",
        " | |___  |_____|   ___) || | | || (_) || |_) |",
        " |_____|          |____/ |_| |_| \\___/ | .__/ ",
        "                                       |_|    "
    };

    /** Lines of the shopping cart picture. */
    private static final String[] CART = {
        " ________",
        "|E-SHOP  |\\__",
        "|________|___|",
        "  (o)    (o) "
    };

    /** Column where the cart stops, so that it stands in the middle. */
    private static final int CART_MIDDLE = (SCREEN_WIDTH - 14) / 2;

    /**
     * Startup animation: a shopping cart drives in from the left,
     * stops in the middle and the logo appears above it line by line.
     */
    private static void showStartupAnimation() {
        for (int x = 0; x <= CART_MIDDLE; x += 2) {
            drawScene(0, "", "", x);
            pause(70);
        }
        for (int lines = 1; lines <= LOGO.length; lines++) {
            drawScene(lines, "", "", CART_MIDDLE);
            pause(150);
        }
        drawScene(LOGO.length, "Terminal E-Commerce Application", "Welcome!", CART_MIDDLE);
        pause(1200);
    }

    /**
     * Shutdown animation: the goodbye message is shown and
     * the shopping cart drives away to the right.
     */
    private static void showShutdownAnimation() {
        for (int x = CART_MIDDLE; x <= SCREEN_WIDTH; x += 2) {
            drawScene(0, "Thank you for shopping with us!", "See you soon!", x);
            pause(70);
        }
        pause(800);
    }

    /**
     * Clears the terminal and draws one picture (frame) of the animation.
     *
     * @param logoLines how many lines of the logo are shown (0 = none)
     * @param line1     first text line under the logo (yellow)
     * @param line2     second text line under the logo (cyan)
     * @param cartX     column where the left side of the cart is drawn
     */
    private static void drawScene(int logoLines, String line1, String line2, int cartX) {
        String[] colors = {RED, YELLOW, GREEN, CYAN, "\u001B[34m", "\u001B[35m"};

        // \033[H moves the cursor to the top left, \033[2J clears the screen
        System.out.print("\033[H\033[2J");
        System.out.println();

        int logoStart = (SCREEN_WIDTH - LOGO[0].length()) / 2;
        for (int i = 0; i < LOGO.length; i++) {
            if (i < logoLines) {
                System.out.println(spaces(logoStart) + colors[i] + LOGO[i] + RESET);
            } else {
                System.out.println();
            }
        }

        System.out.println();
        System.out.println(spaces((SCREEN_WIDTH - line1.length()) / 2) + YELLOW + line1 + RESET);
        System.out.println(spaces((SCREEN_WIDTH - line2.length()) / 2) + CYAN + line2 + RESET);
        System.out.println();

        for (int i = 0; i < CART.length; i++) {
            String line = spaces(cartX) + CART[i];
            // cut the part of the cart that is outside the screen
            if (line.length() > SCREEN_WIDTH) {
                line = line.substring(0, SCREEN_WIDTH);
            }
            System.out.println(YELLOW + line + RESET);
        }

        String road = "";
        for (int i = 0; i < SCREEN_WIDTH; i++) {
            road = road + "=";
        }
        System.out.println("\u001B[90m" + road + RESET);
        System.out.flush();
    }

    /**
     * Returns a text made of the given number of spaces.
     *
     * @param count how many spaces
     * @return the spaces (empty text if count is 0 or less)
     */
    private static String spaces(int count) {
        String result = "";
        for (int i = 0; i < count; i++) {
            result = result + " ";
        }
        return result;
    }

    /**
     * Waits for the given time so the animation can be seen.
     *
     * @param milliseconds how long to wait
     */
    private static void pause(int milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Prints an error message in red with an [ERROR] label.
     *
     * @param message text of the error
     */
    private static void printError(String message) {
        System.out.println(RED + "[ERROR] " + message + RESET);
    }

    /**
     * Prints an information message in yellow.
     *
     * @param message text of the message
     */
    private static void printInfo(String message) {
        System.out.println(YELLOW + message + RESET);
    }

    /**
     * Prints a success message in green.
     *
     * @param message text of the message
     */
    private static void printSuccess(String message) {
        System.out.println(GREEN + message + RESET);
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
            if ("Seller".equals(roleLabel)) {
                System.out.println("2. Manage products");
                System.out.println("3. My sales");
            }
            System.out.println("0. Logout");
    
            String choice = console.readLine("Choose an option: ");
            if (choice == null || choice.strip().equals("0")) {
                return;
            }
    
            switch (choice.strip()) {
                case "1" -> customerMenu(console, users, userId, fullName, "Back");
                case "2", "3" -> {
                    if ("Seller".equals(roleLabel)) {
                        showSellerMenu(console, userId, choice.strip());
                    } else {
                        printError("Invalid option.");
                    }
                }
                default -> printError("Invalid option.");
            }
        }
    }

    /**
 * Opens a product management or sales screen for the signed-in seller.
 *
 * @param console terminal used to read menu input
 * @param sellerId ID of the signed-in seller
 * @param choice seller menu option
 */
private static void showSellerMenu(Console console, int sellerId, String choice) {
    java.util.function.Supplier<String> readLine = () -> {
        String line = console.readLine();
        if (line == null) {
            throw new java.util.NoSuchElementException("Terminal input closed.");
        }
        return line;
    };

    try {
        if ("2".equals(choice)) {
            new SellerProductMenu(readLine, sellerId).show();
        } else {
            new SellerSalesMenu(readLine, sellerId).show();
        }
    } catch (java.util.NoSuchElementException exception) {
        // Terminal input ended. Return to the caller.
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
                printError("Invalid option.");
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
                            printInfo("That is already the current value.");
                        }
                    }
                    case "4", "5", "6" -> {
                        String answer = console.readLine("Undo the latest change to %s? (y/N): ", field.label);
                        if (answer == null || !answer.strip().equalsIgnoreCase("y")) {
                            printInfo("Undo cancelled.");
                            continue;
                        }
                        if (users.undoLastAccountChange(userId, field)) {
                            System.out.println(GREEN + field.label + " restored." + RESET);
                        } else {
                            printInfo("There is no change to undo for this field.");
                        }
                    }
                }
            } catch (IllegalArgumentException exception) {
                System.out.println(RED + "[ERROR] " + exception.getMessage() + RESET);
            } catch (java.sql.SQLIntegrityConstraintViolationException exception) {
                System.out.println(RED + "[ERROR] That value may already be in use. No change was saved." + RESET);
            } catch (SQLException exception) {
                System.out.println(RED + "[ERROR] Could not save the change. Please try again." + RESET);
            }
         
        }
    }

        /**
     * Opens the catalog and adds selected products to the signed-in user's cart.
     *
     * @param console terminal used to read menu choices
     * @param userId ID of the signed-in user
     */
private static void showCatalog(Console console, int userId) {
    ShoppingCartRepository cart = new ShoppingCartRepository();

    try {
        new ProductCatalogMenu(() -> {
            String line = console.readLine();
            if (line == null) {
                throw new NoSuchElementException("Terminal input closed.");
            }
            return line;
        }, (productId, quantity) -> {
            try {
                cart.addProduct(userId, productId, quantity);
                return true;
            } catch (IllegalStateException exception) {
                printError(exception.getMessage());
                return false;
            }
        }).show();
    } catch (NoSuchElementException exception) {
        // Terminal input ended. Return to the caller.
    }
}

    /**
     * Displays the cart and its estimated total before any coupon discount.
     *
     * @param userId ID of the signed-in user
     */
    private static void viewCart(int userId) {
        try {
            var lines = new ShoppingCartRepository().findCartLines(userId);
            if (lines.isEmpty()) {
                printInfo("Your cart is empty.");
                return;
            }

            CartPricing.Totals totals = CartPricing.calculate(lines);

            System.out.println("\n" + CYAN + "Shopping Cart" + RESET);
            for (var line : lines) {
                BigDecimal lineTotal = line.price().multiply(BigDecimal.valueOf(line.quantity()));
                System.out.printf("#%d %s | %d x %.2f TL | %.2f TL%n",
                        line.productId(), line.name(), line.quantity(), line.price(), lineTotal);
            }
            
            System.out.printf("Subtotal: %.2f TL%n", totals.subtotal());
            System.out.printf("VAT: %.2f TL%n", totals.vat());
            System.out.printf("Shipping: %.2f TL%n", totals.shipping());
            System.out.printf(GREEN + "Total before coupon: %.2f TL" + RESET + "%n",
        totals.totalBeforeCoupon());
        } catch (SQLException exception) {
            printError("Could not load your cart. Please try again.");
        }
    }
        /**
     * Reads a product ID and removes that product from the user's cart.
     *
     * @param console terminal used to read the product ID
     * @param userId ID of the signed-in user
     */
        private static void removeProductFromCart(Console console, int userId) {
            String input = console.readLine("Product ID to remove (Enter to cancel): ");
            if (input == null || input.isBlank()) {
                return;
            }
    
            try {
                int productId = Integer.parseInt(input.strip());
                if (productId <= 0) {
                    printError("Enter a positive product ID.");
                    return;
                }
    
                if (new ShoppingCartRepository().removeProduct(userId, productId)) {
                    printSuccess("Product removed from cart.");
                } else {
                    printError("That product is not in your cart.");
                }
            } catch (NumberFormatException exception) {
                printError("Enter a whole number for the product ID.");
            } catch (SQLException exception) {
                printError("Could not remove the product from your cart.");
            }
        }
        /**
     * Shows the total and asks for confirmation before placing an order.
     *
     * @param console terminal used to read the coupon and confirmation
     * @param userId ID of the signed-in buyer
     */
        private static void checkout(Console console, int userId) {
            String couponCode = console.readLine("Coupon code (Enter for no coupon): ");
            if (couponCode == null) {
                return;
            }
    
            CheckoutService service = new CheckoutService();
            try {
                CheckoutService.CheckoutQuote quote = service.preview(userId, couponCode);

                System.out.println("\n" + CYAN + "Checkout Summary" + RESET);
                System.out.printf("Subtotal: %.2f TL%n", quote.totals().subtotal());
                System.out.printf("VAT: %.2f TL%n", quote.totals().vat());
                System.out.printf("Shipping: %.2f TL%n", quote.totals().shipping());
                System.out.printf("Discount: %.2f TL%n", quote.discount());
                System.out.printf(GREEN + "Total to pay: %.2f TL" + RESET + "%n", quote.total());
    
                String answer = console.readLine("Place order with Cash on Delivery? (y/N): ");
                if (answer == null || !answer.strip().equalsIgnoreCase("y")) {
                    printInfo("Checkout cancelled.");
                    return;
                }
    
                int orderId = service.checkout(userId, couponCode, quote.total());
                System.out.printf(GREEN + "Order #%d completed. Payment method: Cash on Delivery." + RESET + "%n", orderId);
            } catch (IllegalStateException exception) {
                System.out.println(RED + "[ERROR] " + exception.getMessage() + RESET);
            } catch (SQLException exception) {
                System.out.println(RED + "[ERROR] Checkout failed. Please try again." + RESET);
            }
        }
        /**
     * Displays the signed-in buyer's recorded orders.
     *
     * @param userId ID of the signed-in buyer
     */
        private static void showOrderHistory(int userId) {
            try {
                var orders = new CheckoutService().findOrders(userId);
                if (orders.isEmpty()) {
                    printInfo("You have no orders yet.");
                    return;
                }
    
                System.out.println("\n" + CYAN + "Order History" + RESET);
                for (var order : orders) {
                    System.out.printf("#%d | %s | %.2f TL | %s%n",
                            order.id(), order.createdAt(), order.total(), order.status());
                }
            } catch (SQLException exception) {
                System.out.println(RED + "[ERROR] Could not load your order history." + RESET);
            }
        }
            /**
     * Reads an order ID and displays the reward coupon.
     *
     * @param console terminal used to read the order ID
     * @param userId ID of the signed-in buyer
     */
    private static void claimOrderReward(Console console, int userId) {
        String input = console.readLine("Order ID from Order History (Enter to cancel): ");
        if (input == null || input.isBlank()) {
            return;
        }

        try {
            int orderId = Integer.parseInt(input.strip());
            if (orderId <= 0) {
                printError("Enter a positive order ID.");
                return;
            }

            var boxes = new java.util.ArrayList<>(
                java.util.Arrays.asList(CheckoutService.BoxReward.values()));
        java.util.Collections.shuffle(boxes);
        
        System.out.println("Choose a reward box:  [1]  [2]  [3]");
        
        int boxNumber;
        while (true) {
            String choice = console.readLine("Box number (1-3, Enter to cancel): ");
            if (choice == null || choice.isBlank()) {
                return;
            }
        
            choice = choice.strip();
            if (choice.equals("1") || choice.equals("2") || choice.equals("3")) {
                boxNumber = Integer.parseInt(choice);
                break;
            }
        
            printError("Please enter 1, 2, or 3.");
        }
        
        CheckoutService.BoxReward reward = boxes.get(boxNumber - 1);
        String code = new CheckoutService().claimOrderReward(userId, orderId, reward);
        System.out.printf(GREEN + "Box %d revealed %s! Coupon code: %s" + RESET + "%n",
                boxNumber, reward.description(), code);
                
        } catch (NumberFormatException exception) {
            printError("Enter a whole number for the order ID.");
        } catch (IllegalStateException exception) {
            System.out.println(RED + "[ERROR] " + exception.getMessage() + RESET);
        } catch (SQLException exception) {
            System.out.println(RED + "[ERROR] Could not claim the reward. Please try again." + RESET);
        }
    }
    } 

        