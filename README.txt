SUPERMARKET BILLING AND INVENTORY MANAGEMENT SYSTEM
Java Swing Mini Project

FILES
-----
SupermarketSystem.java : Complete application source code.

REQUIREMENTS
------------
- Windows laptop (or another desktop OS)
- JDK 17 or later (JDK 25 is also suitable)
- No external libraries required

LOGIN
-----
Username: admin
Password: admin

RUN ON WINDOWS
--------------
1. Install a JDK from https://www.oracle.com/java/technologies/downloads/
2. Save SupermarketSystem.java in a folder.
3. Open Command Prompt in that folder.
4. Check Java:
       java -version
       javac -version
5. Compile:
       javac SupermarketSystem.java
6. Run:
       java SupermarketSystem

The first run creates sample products and a products.csv file.
Completed sales are stored in sales.csv.
Keep the CSV files in the same folder as the program.

FEATURES
--------
- Login screen
- Dashboard
- Add products and view inventory
- Update stock
- Grocery, Electronics and General product categories
- Category-specific discounts
- Customer billing and printable-style receipt area
- Two billing counter actions using background workers
- Sales report from saved transactions
- Local CSV file storage
- Input validation and exception handling

OOP CONCEPTS DEMONSTRATED
-------------------------
- Inheritance: GroceryProduct and ElectronicsProduct extend Product.
- Polymorphism: getDiscountRate() is overridden by product subclasses.
- Exception handling: invalid fields and stock conditions are checked.
- Threading: billing tasks run using SwingWorker.
- File handling: products.csv and sales.csv.
- Collections: LinkedHashMap and ArrayList.
- Event handling: Swing ActionListener button events.

IMPORTANT
---------
This is a ready-to-run academic starter application. Test it on your laptop.
The two billing-counter buttons demonstrate concurrent/background billing tasks;
the app uses synchronized inventory operations to protect stock updates.
Capture your own screenshots after running it and use those in the report.
