# Terminal-Based E-Commerce Application

## Group 29 Members

- Sıla Kılınç
- Şimal Ersuz
- Duru Kaya
- Orhun Bayraktar

## Project Description

We developed a terminal-based e-commerce application using Java.The application stores data such as product and order information in MySQL.

## Features and Achievements
- The application displays ASCII animations at startup and shutdown. 

- The application features a colorful console interface.

- Customers can register, log in, log out, browse/search/sort products, manage their shopping
carts, check out with or without a coupon, win coupons, rate products they have purchased.

- Customers can view their purchase history, modify account settings and undo
changes, apply to become a Seller.

- Sellers can perform all customer operations and add,update,delete their own products, view own
product sales history, view own statistics.

- Admins can perform all customer operations and approve or reject seller applications, view all
users and products, view system wide statistics, undo own administrative actions.

- In the product catalog, products can be listed, searched by name, filtered by category, and sorted in ascending or descending order based on the selected field.

- Products selected from the catalog can be added to the cart by entering the quantity, and they can be removed from the cart.

- The cart total displays the product price, the VAT amount, and the shipping fee. Customers can place an order with or without a coupon. If a coupon is entered, the discount is applied to the total payment amount.

- After a successful order, inventory is reduced; if inventory is insufficient, the order will not be fulfilled

- After completing their order, customers can win a coupon by playing a mini game where they choose one of three boxes. And they can use the coupon on future purchases.

- Customers can only rate the products they have purchased, and average ratings are displayed in the catalog

- The only supported payment method is cash on delivery.

- The data is stored in MySQL, and if invalid input is entered, the application displays an error message.

## Required Setup

1. Start the MySQL server on `127.0.0.1:3306`.
2. Create an empty database named  `ecommerce_db` and give `myuser` access to it.
3. From the project root, import the schema and initial data:

   ```zsh
   mysql -h 127.0.0.1 -P 3306 -u myuser -p ecommerce_db < db/schema.sql
   ```

4. Set the mySQL password for application
     ```zsh
   export ECOMMERCE_DB_PASSWORD='<MySQL password for myuser>'
     ```

## Build and Run

1. Install the JDK. Tested with JDK 27 on MacOS
2. From the project root, compile and run the application in the same zsh terminal where you set `ECOMMERCE_DB_PASSWORD`:

   ```zsh
   javac -encoding UTF-8 -cp "lib/*" -d out src/**/*.java &&
   java -cp "out:lib/*" Main
   ```
