import java.io.Console;
import java.sql.Connection;
import java.sql.SQLException;

import service.AdminService;
import service.RatingService;
import service.SellerApplicationService;

/** Connects seller applications, administration, and product ratings to the terminal. */
final class AdminRatingMenus {
    private static final String CYAN = "\u001B[36m";
    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";

    private AdminRatingMenus() {
    }

    /**
     * Submits a seller application for the signed-in user.
     * @param userId signed-in user ID
     */
    static void applyForSeller(int userId) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            boolean submitted = new SellerApplicationService(connection).applyForSeller(userId);
            printResult(submitted, "Seller application submitted.", "You are not eligible to apply at this time.");
        } catch (SQLException exception) {
            System.out.println(RED + "[ERROR] Could not submit the seller application. Please try again." + RESET);
        }
    }

    /**
     * Reads and saves a rating for a product purchased by the signed-in user.
     * @param console terminal used to read the rating
     * @param userId signed-in user ID
     */
    static void rateProduct(Console console, int userId) {
        Integer productId = readPositiveInt(console, "Product ID (Enter to cancel): ");
        if (productId == null) {
            return;
        }
        Integer score = readPositiveInt(console, "Rating from 1 to 5 (Enter to cancel): ");
        if (score == null) {
            return;
        }
        if (score > 5) {
            System.out.println(RED + "[ERROR] Rating must be between 1 and 5." + RESET);
            return;
        }
        String comment = console.readLine("Comment (optional, up to 255 characters): ");
        if (comment == null) {
            return;
        }
        if (comment.codePointCount(0, comment.length()) > 255) {
            System.out.println(RED + "[ERROR] Comment must be at most 255 characters." + RESET);
            return;
        }

        try (Connection connection = DatabaseConnection.getConnection()) {
            RatingService ratings = new RatingService(connection);
            if (ratings.rateProduct(userId, productId, score, comment.isBlank() ? null : comment.strip())) {
                System.out.println(GREEN + "Rating saved." + RESET);
            }
        } catch (SQLException exception) {
            System.out.println(RED + "[ERROR] Could not save the rating. Please try again." + RESET);
        }
    }

    /**
     * Shows administrative actions and lets the administrator open the customer menu.
     * @param console terminal used to read menu choices
     * @param adminId signed-in administrator ID
     * @param fullName name displayed in the menu
     * @param openCustomerMenu action that opens the shared customer menu
     */
    static void showAdmin(Console console, int adminId, String fullName, Runnable openCustomerMenu) {
        while (true) {
            System.out.printf("%n%sAdmin Menu (%s)%s%n", CYAN, fullName, RESET);
            System.out.println("1. Customer Menu");
            System.out.println("2. View pending seller applications");
            System.out.println("3. Approve a seller application");
            System.out.println("4. Reject a seller application");
            System.out.println("5. Undo last administrative action");
            System.out.println("6. View all users");
            System.out.println("7. View all products");
            System.out.println("8. View system statistics");
            System.out.println("0. Logout");

            String input = console.readLine("Choose an option: ");
            if (input == null || input.strip().equals("0")) {
                return;
            }
            switch (input.strip()) {
                case "1" -> openCustomerMenu.run();
                case "2", "3", "4", "5", "6", "7", "8" ->
                        runAdminAction(console, adminId, input.strip());
                default -> System.out.println(RED + "[ERROR] Invalid option." + RESET);
            }
        }
    }

    /**
     * Runs the selected administrative operation using a connection scoped to that operation.
     * @param console terminal used to read an application ID
     * @param adminId signed-in administrator ID
     * @param choice selected menu option
     */
    private static void runAdminAction(Console console, int adminId, String choice) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            AdminService admin = new AdminService(connection);
            switch (choice) {
                case "2" -> admin.viewPendingApplications(adminId);
                case "3", "4" -> {
                    // show the pending applications first, so the admin can see the IDs
                    admin.viewPendingApplications(adminId);
                    Integer applicantId = readPositiveInt(console, "Applicant user ID (Enter to cancel): ");
                    if (applicantId == null) {
                        return;
                    }
                    boolean approve = choice.equals("3");
                    boolean updated = approve
                            ? admin.approveSeller(adminId, applicantId)
                            : admin.rejectSeller(adminId, applicantId);
                    printResult(updated, approve ? "Application approved." : "Application rejected.",
                            "No pending application was updated.");
                }
                case "5" -> printResult(admin.undoLastAction(adminId),
                        "Last administrative action undone.", "No administrative action could be undone.");
                case "6" -> admin.viewAllUsers(adminId);
                case "7" -> admin.viewAllProducts(adminId);
                case "8" -> admin.viewStatistics(adminId);
            }
        } catch (SQLException exception) {
            System.out.println(RED + "[ERROR] Could not complete the administrative action. Please try again." + RESET);
        }
    }

    /**
     * Reads a positive whole number or returns to the menu on cancellation.
     * @param console terminal used to read input
     * @param prompt prompt displayed to the user
     * @return the positive number, or null if cancelled or invalid
     */
    private static Integer readPositiveInt(Console console, String prompt) {
        String input = console.readLine("%s", prompt);
        if (input == null || input.isBlank()) {
            return null;
        }
        try {
            int number = Integer.parseInt(input.strip());
            if (number > 0) {
                return number;
            }
        } catch (NumberFormatException exception) {
            // Report invalid numerical input below.
        }
        System.out.println(RED + "[ERROR] Enter a positive whole number." + RESET);
        return null;
    }

    /**
     * Displays the outcome of a service operation.
     * @param success whether the operation changed a record
     * @param successMessage message for a successful operation
     * @param failureMessage message when no record changed
     */
    private static void printResult(boolean success, String successMessage, String failureMessage) {
        if (success) {
            System.out.println(GREEN + successMessage + RESET);
        } else {
            System.out.println(YELLOW + failureMessage + RESET);
        }
    }
}
