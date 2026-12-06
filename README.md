# Terminal-Based E-Commerce Application

## Group 29

-- Name --     -- ID --
Sıla Kılınç 
Şimal Ersuz  (20231701065)
Duru Kaya
Orhun Bayraktar

## Project Description

This project is an e-commerce application that runs in the terminal. It is written in Java, keeps all of its data in a MySQL database and has a colorful console interface.

The application has three user roles: **Customer**, **Seller** and **Admin**. Each role sees its own menu and can only perform the operations allowed for it.

The code is built on object-oriented programming principles:

- **Inheritance:** `Customer` extends the abstract `User` class, and `Seller` and `Admin` extend `Customer`, so they keep all customer operations.
- **Polymorphism:** each role overrides the same `openMenu` method, so after login the right menu is opened through a `User` reference.
- **Encapsulation:** class fields are private and are accessed through methods.
- **Abstraction:** shared behavior is defined in the abstract `User` class and the `CartHandler` interface, and database access is kept separate from the user interface.

## Features

### Login and Registration
- Users can log in or register. Every new account is created as a Customer.
- Passwords are hashed with PBKDF2WithHmacSHA256; they are never stored as plain text.
- The password is hidden on the screen while it is being typed.
- After a failed login attempt, the user is asked again.
- The logged-in user's first and last name are shown above every menu. Turkish characters are fully supported.

### Product Catalog
- The catalog contains 45 products in 3 categories (15 products per category).
- Products can be searched by name and listed by category.
- Products can be sorted by name, price, rating or stock, in ascending or descending order.
- The catalog shows 20 products per page.

### Cart and Checkout
- Products can be added to and removed from the cart.
- The total, the VAT and the shipping fee are shown separately. Shipping costs 49.90 TL and is free for orders of 500 TL or more (VAT included).
- The only payment method is cash on delivery (COD).
- When an order is completed, stock is reduced. If there is not enough stock, the order cannot be placed.

### Coupons
- Every completed order gives the customer one chance to win a coupon.
- The customer picks one of three boxes and wins a 25 TL, 50 TL or 10% discount coupon.
- Coupons can be used during checkout.

### Ratings
- Products are rated from 1 to 5.
- Only customers who bought a product can rate it, and each product can be rated only once per customer.
- The average rating of each product is shown in the catalog.

### Account Settings
- Users can change their first name, last name and email.
- Changes can be undone; the application asks for confirmation before undoing.

### Seller
- Sellers can do everything a Customer can do.
- Sellers can add, update and delete only their own products. Deletion is a soft delete, so the product stays in the database for order history.
- Sellers cannot buy their own products.
- Sellers can view their sales history and statistics: number of orders, units sold, revenue, average rating, best-selling product and low-stock warnings.

### Admin
- Admins can approve or reject seller applications. Pending applications are listed first.
- Admins can undo their own actions.
- Admins can view all users and products and examine system-wide statistics.

### Interface and Security
- A shopping cart animation is played when the application starts and when it closes.
- Error messages are shown in red and start with `[ERROR]`.
- Invalid input does not crash the program; the same field is asked again.
- All database queries use `PreparedStatement`, which protects the application against SQL injection.

## Requirements

- **Java 21 or newer** (JDK)
- **MySQL 8**, with the user `myuser@localhost` and the password `1234`
- **MySQL JDBC driver:** `lib/mysql-connector-j-8.2.0.jar` is already included in the repository, so nothing extra needs to be downloaded.

If the MySQL user does not exist yet, create it as the MySQL root user:

```sql
CREATE USER 'myuser'@'localhost' IDENTIFIED BY '1234';
GRANT ALL PRIVILEGES ON ecommerce_db.* TO 'myuser'@'localhost';
FLUSH PRIVILEGES;
```

## How to Run

All commands below are run from the project root.

1. **Create the database** (in the MySQL console):

   ```sql
   CREATE DATABASE ecommerce_db CHARACTER SET utf8mb4 COLLATE utf8mb4_turkish_ci;
   ```

2. **Import the schema and the initial data:**

   ```bash
   mysql -u myuser -p ecommerce_db < db/schema.sql
   ```

3. **Compile the source code:**

   ```bash
   javac -encoding UTF-8 -d out $(find src -name "*.java")
   ```

4. **Run the application:**

   ```bash
   java -cp "out:lib/mysql-connector-j-8.2.0.jar" Main
   ```

   On Windows, use `;` instead of `:` in the classpath:

   ```bash
   java -cp "out;lib/mysql-connector-j-8.2.0.jar" Main
   ```

5. **Note:** The application must be started from a real terminal, because hidden password input does not work inside some IDE consoles.

## Test Users

| Role | Username | Password |
|------|----------|----------|
| Customer | `cust` | `cust` |
| Seller | `sell` | `sell` |
| Seller | `sell2` | `sell2` |
| Admin | `admin` | `admin` |

## Submitted Files

- `src/` – Java source code
- `docs/` – Javadoc documentation
- `ecommerce_db_export.sql` – export of the database
- Demo video

## Note on the Database Password

The database password (`1234`) is written directly in the code. This was done on purpose for this course project: the database runs only on the local machine, contains only test data, and the fixed password lets the application be set up and graded without extra configuration. In a real application the password would not be kept in the source code; it would be read from an environment variable or a configuration file that is not shared.

## Contributions

- **Şimal Ersuz:** product catalog, seller product management, seller sales statistics and the final bug fixes.
- **Sıla Kılınç:**Database setup and schema, registration and login, integration of the role menus into the main application, and completion of the cart, checkout, and coupon box game.
- **Duru Kaya:** Initial implementation of the shopping cart.
- **Orhun Bayraktar:** Seller application processing, admin operations, and product ratings.
