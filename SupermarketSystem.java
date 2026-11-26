import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/*
 * Supermarket Billing and Inventory Management System
 * Single-file Java Swing application.
 * Demo login: admin / admin
 */

// ---------- INHERITANCE + POLYMORPHISM ----------
abstract class Product {
    protected int id;
    protected String name;
    protected double price;
    protected int quantity;

    public Product(int id, String name, double price, int quantity) {
        if (id <= 0 || name == null || name.trim().isEmpty()
                || price < 0 || quantity < 0) {
            throw new IllegalArgumentException("Enter valid product details.");
        }
        this.id = id;
        this.name = name.trim();
        this.price = price;
        this.quantity = quantity;
    }

    public abstract String getCategory();
    public abstract double getDiscountRate();

    public double getDiscountAmount(int count) {
        return price * count * getDiscountRate() / 100.0;
    }

    public double getLineTotal(int count) {
        return price * count - getDiscountAmount(count);
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) {
        if (quantity < 0) throw new IllegalArgumentException("Stock cannot be negative.");
        this.quantity = quantity;
    }
}

class GroceryProduct extends Product {
    public GroceryProduct(int id, String name, double price, int quantity) {
        super(id, name, price, quantity);
    }
    public String getCategory() { return "Grocery"; }
    public double getDiscountRate() { return 5.0; }
}

class ElectronicsProduct extends Product {
    public ElectronicsProduct(int id, String name, double price, int quantity) {
        super(id, name, price, quantity);
    }
    public String getCategory() { return "Electronics"; }
    public double getDiscountRate() { return 10.0; }
}

class GeneralProduct extends Product {
    public GeneralProduct(int id, String name, double price, int quantity) {
        super(id, name, price, quantity);
    }
    public String getCategory() { return "General"; }
    public double getDiscountRate() { return 2.0; }
}

// ---------- COLLECTIONS + FILE HANDLING + SYNCHRONIZED INVENTORY ----------
class Inventory {
    private final Map<Integer, Product> products = new LinkedHashMap<>();
    private final Path file = Paths.get("products.csv");

    public synchronized Collection<Product> all() {
        return new ArrayList<>(products.values());
    }

    public synchronized Product find(int id) {
        return products.get(id);
    }

    public synchronized void add(Product p) {
        if (products.containsKey(p.getId()))
            throw new IllegalArgumentException("Product ID already exists.");
        products.put(p.getId(), p);
        save();
    }

    public synchronized void updateStock(int id, int amount) {
        Product p = products.get(id);
        if (p == null) throw new IllegalArgumentException("Product not found.");
        if (amount < 0) throw new IllegalArgumentException("Stock cannot be negative.");
        p.setQuantity(amount);
        save();
    }

    public synchronized void deductStock(int id, int count) {
        Product p = products.get(id);
        if (p == null) throw new IllegalArgumentException("Product ID " + id + " not found.");
        if (count <= 0) throw new IllegalArgumentException("Quantity must be greater than zero.");
        if (count > p.getQuantity())
            throw new IllegalArgumentException("Insufficient stock for " + p.getName()
                    + ". Available: " + p.getQuantity());
        p.setQuantity(p.getQuantity() - count);
        save();
    }

    public synchronized void load() {
        if (!Files.exists(file)) {
            addSampleProducts();
            save();
            return;
        }
        try (BufferedReader br = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] a = line.split(",", -1);
                if (a.length != 5) continue;
                int id = Integer.parseInt(a[0]);
                String name = a[1];
                String category = a[2];
                double price = Double.parseDouble(a[3]);
                int qty = Integer.parseInt(a[4]);
                Product p;
                if ("Grocery".equals(category)) p = new GroceryProduct(id, name, price, qty);
                else if ("Electronics".equals(category)) p = new ElectronicsProduct(id, name, price, qty);
                else p = new GeneralProduct(id, name, price, qty);
                products.put(id, p);
            }
            if (products.isEmpty()) addSampleProducts();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null,
                    "Could not read products.csv. Starting with sample products.\n" + ex.getMessage());
            products.clear();
            addSampleProducts();
            save();
        }
    }

    private void addSampleProducts() {
        products.put(101, new GroceryProduct(101, "Rice 1kg", 60, 30));
        products.put(102, new GroceryProduct(102, "Milk 1L", 30, 25));
        products.put(103, new GroceryProduct(103, "Cooking Oil 1L", 145, 20));
        products.put(201, new ElectronicsProduct(201, "LED Bulb", 120, 15));
        products.put(202, new ElectronicsProduct(202, "Electric Kettle", 899, 8));
        products.put(301, new GeneralProduct(301, "Bath Soap", 40, 40));
    }

    public synchronized void save() {
        try (BufferedWriter bw = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            for (Product p : products.values()) {
                bw.write(p.getId() + "," + p.getName().replace(",", " ")
                        + "," + p.getCategory() + "," + p.getPrice()
                        + "," + p.getQuantity());
                bw.newLine();
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(null, "Unable to save products: " + ex.getMessage());
        }
    }
}

class SalesStore {
    private final Path file = Paths.get("sales.csv");
    private final AtomicInteger counter = new AtomicInteger(1);

    public synchronized void record(String text) {
        try (BufferedWriter bw = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            bw.write(text);
            bw.newLine();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(null, "Unable to save sale: " + ex.getMessage());
        }
    }

    public int nextBillNumber() { return counter.getAndIncrement(); }

    public String readAll() {
        if (!Files.exists(file)) return "No sales recorded yet.";
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return "Unable to read sales: " + ex.getMessage();
        }
    }
}

// ---------- GUI + EVENT HANDLING + BILLING THREADS ----------
public class SupermarketSystem extends JFrame {
    private final Inventory inventory = new Inventory();
    private final SalesStore sales = new SalesStore();

    private DefaultTableModel productModel;
    private DefaultTableModel cartModel;
    private DefaultTableModel reportModel;
    private JTable productTable;
    private JTable cartTable;
    private JLabel statusLabel;
    private JLabel totalLabel;
    private JTextField idField, nameField, priceField, qtyField;
    private JComboBox<String> categoryBox;
    private JTextField billIdField, billQtyField;
    private JTextArea receiptArea;
    private double lastTotal = 0;

    public SupermarketSystem() {
        super("Supermarket Billing and Inventory Management System");
        inventory.load();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 680);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JLabel heading = new JLabel("SUPERMARKET BILLING & INVENTORY MANAGEMENT", SwingConstants.CENTER);
        heading.setFont(new Font("Arial", Font.BOLD, 22));
        heading.setForeground(new Color(25, 65, 110));
        heading.setBorder(BorderFactory.createEmptyBorder(15, 8, 15, 8));
        add(heading, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", createDashboard());
        tabs.addTab("Products & Inventory", createProductsPanel());
        tabs.addTab("Billing Counter", createBillingPanel());
        tabs.addTab("Sales Reports", createReportsPanel());
        add(tabs, BorderLayout.CENTER);

        statusLabel = new JLabel(" Ready | Demo login: admin / admin");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        add(statusLabel, BorderLayout.SOUTH);
        refreshProducts();
    }

    private JPanel createDashboard() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));
        JLabel welcome = new JLabel("<html><div style='text-align:center'>"
                + "<h1>Welcome to Supermarket System</h1>"
                + "<p>Manage products, inventory, customer bills and sales.</p></div></html>",
                SwingConstants.CENTER);
        panel.add(welcome, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(2, 2, 15, 15));
        cards.add(dashboardCard("PRODUCT MANAGEMENT", "Add and view supermarket products"));
        cards.add(dashboardCard("INVENTORY", "Update and monitor available stock"));
        cards.add(dashboardCard("BILLING COUNTER", "Create customer bills and discounts"));
        cards.add(dashboardCard("SALES REPORT", "View saved sales transactions"));
        panel.add(cards, BorderLayout.CENTER);

        JLabel note = new JLabel("<html><center>Products and sales are saved locally in CSV files.<br>"
                + "Use the tabs above to operate the application.</center></html>", SwingConstants.CENTER);
        panel.add(note, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel dashboardCard(String title, String desc) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setBorder(BorderFactory.createTitledBorder(title));
        JLabel l = new JLabel(desc, SwingConstants.CENTER);
        l.setFont(new Font("Arial", Font.PLAIN, 14));
        p.add(l);
        return p;
    }

    private JPanel createProductsPanel() {
        JPanel outer = new JPanel(new BorderLayout(10, 10));
        outer.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] cols = {"ID", "Name", "Category", "Price (Rs.)", "Stock"};
        productModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        productTable = new JTable(productModel);
        outer.add(new JScrollPane(productTable), BorderLayout.CENTER);

        JPanel form = new JPanel(new GridLayout(2, 5, 8, 6));
        form.setBorder(BorderFactory.createTitledBorder("Add New Product / Update Stock"));
        idField = new JTextField();
        nameField = new JTextField();
        priceField = new JTextField();
        qtyField = new JTextField();
        categoryBox = new JComboBox<>(new String[]{"Grocery", "Electronics", "General"});
        form.add(new JLabel("Product ID")); form.add(new JLabel("Product Name"));
        form.add(new JLabel("Price")); form.add(new JLabel("Quantity"));
        form.add(new JLabel("Category"));
        form.add(idField); form.add(nameField); form.add(priceField);
        form.add(qtyField); form.add(categoryBox);

        JButton add = new JButton("Add Product");
        JButton update = new JButton("Update Stock");
        JButton refresh = new JButton("Refresh");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.add(add); buttons.add(update); buttons.add(refresh);

        add.addActionListener(e -> addProduct());
        update.addActionListener(e -> updateStock());
        refresh.addActionListener(e -> refreshProducts());

        JPanel south = new JPanel(new BorderLayout());
        south.add(form, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);
        outer.add(south, BorderLayout.SOUTH);
        return outer;
    }

    private JPanel createBillingPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        billIdField = new JTextField(8);
        billQtyField = new JTextField(5);
        JButton addItem = new JButton("Add to Bill");
        JButton removeItem = new JButton("Remove Selected");
        JButton clear = new JButton("Clear Bill");
        top.add(new JLabel("Product ID:")); top.add(billIdField);
        top.add(new JLabel("Quantity:")); top.add(billQtyField);
        top.add(addItem); top.add(removeItem); top.add(clear);
        panel.add(top, BorderLayout.NORTH);

        cartModel = new DefaultTableModel(new String[]{"ID", "Product", "Qty", "Unit Price", "Discount %", "Line Total"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        cartTable = new JTable(cartModel);
        panel.add(new JScrollPane(cartTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(10, 10));
        receiptArea = new JTextArea(8, 35);
        receiptArea.setEditable(false);
        receiptArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        bottom.add(new JScrollPane(receiptArea), BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(4, 1, 5, 5));
        totalLabel = new JLabel("Total: Rs. 0.00", SwingConstants.CENTER);
        totalLabel.setFont(new Font("Arial", Font.BOLD, 18));
        JButton generate = new JButton("Generate Bill");
        JButton counter2 = new JButton("Process at Counter 2");
        actions.add(totalLabel); actions.add(generate); actions.add(counter2);
        JLabel hint = new JLabel("<html><center>Counter 1 / Counter 2<br>run as separate tasks</center></html>", SwingConstants.CENTER);
        actions.add(hint);
        bottom.add(actions, BorderLayout.EAST);
        panel.add(bottom, BorderLayout.SOUTH);

        addItem.addActionListener(e -> addCartItem());
        removeItem.addActionListener(e -> removeCartItem());
        clear.addActionListener(e -> clearCart());
        generate.addActionListener(e -> processBill("Counter 1"));
        counter2.addActionListener(e -> processBill("Counter 2"));
        return panel;
    }

    private JPanel createReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        reportModel = new DefaultTableModel(new String[]{"Saved Sales Transactions"}, 0);
        JTable table = new JTable(reportModel);
        JTextArea reportText = new JTextArea();
        reportText.setEditable(false);
        JButton load = new JButton("Load Sales Report");
        JButton export = new JButton("Show Sales File Location");
        JPanel buttons = new JPanel();
        buttons.add(load); buttons.add(export);
        panel.add(buttons, BorderLayout.NORTH);
        panel.add(new JScrollPane(reportText), BorderLayout.CENTER);
        load.addActionListener(e -> reportText.setText(sales.readAll()));
        export.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Sales are saved in:\n" + new File("sales.csv").getAbsolutePath()));
        return panel;
    }

    private void addProduct() {
        try {
            int id = Integer.parseInt(idField.getText().trim());
            String name = nameField.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            int qty = Integer.parseInt(qtyField.getText().trim());
            String category = (String) categoryBox.getSelectedItem();
            Product p;
            if ("Grocery".equals(category)) p = new GroceryProduct(id, name, price, qty);
            else if ("Electronics".equals(category)) p = new ElectronicsProduct(id, name, price, qty);
            else p = new GeneralProduct(id, name, price, qty);
            inventory.add(p);
            refreshProducts();
            idField.setText(""); nameField.setText(""); priceField.setText(""); qtyField.setText("");
            statusLabel.setText(" Product added successfully.");
        } catch (NumberFormatException ex) {
            showError("Enter numeric values for ID, price and quantity.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void updateStock() {
        try {
            int id = Integer.parseInt(idField.getText().trim());
            int qty = Integer.parseInt(qtyField.getText().trim());
            inventory.updateStock(id, qty);
            refreshProducts();
            statusLabel.setText(" Stock updated successfully.");
        } catch (NumberFormatException ex) {
            showError("Enter a valid product ID and quantity.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void refreshProducts() {
        if (productModel == null) return;
        productModel.setRowCount(0);
        for (Product p : inventory.all()) {
            productModel.addRow(new Object[]{p.getId(), p.getName(), p.getCategory(),
                    String.format("%.2f", p.getPrice()), p.getQuantity()});
        }
    }

    private void addCartItem() {
        try {
            int id = Integer.parseInt(billIdField.getText().trim());
            int qty = Integer.parseInt(billQtyField.getText().trim());
            Product p = inventory.find(id);
            if (p == null) throw new IllegalArgumentException("Product not found.");
            if (qty <= 0 || qty > p.getQuantity())
                throw new IllegalArgumentException("Invalid quantity. Available stock: " + p.getQuantity());

            for (int i = 0; i < cartModel.getRowCount(); i++) {
                if ((int) cartModel.getValueAt(i, 0) == id) {
                    int old = (int) cartModel.getValueAt(i, 2);
                    int updated = old + qty;
                    if (updated > p.getQuantity())
                        throw new IllegalArgumentException("Quantity exceeds available stock.");
                    cartModel.setValueAt(updated, i, 2);
                    cartModel.setValueAt(String.format("%.2f", p.getLineTotal(updated)), i, 5);
                    updateBillTotal();
                    return;
                }
            }
            cartModel.addRow(new Object[]{id, p.getName(), qty,
                    String.format("%.2f", p.getPrice()), p.getDiscountRate(),
                    String.format("%.2f", p.getLineTotal(qty))});
            updateBillTotal();
            billIdField.setText(""); billQtyField.setText("");
        } catch (NumberFormatException ex) {
            showError("Enter a valid product ID and quantity.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void removeCartItem() {
        int row = cartTable.getSelectedRow();
        if (row >= 0) cartModel.removeRow(row);
        updateBillTotal();
    }

    private void clearCart() {
        cartModel.setRowCount(0);
        receiptArea.setText("");
        updateBillTotal();
    }

    private void updateBillTotal() {
        double total = 0;
        for (int i = 0; i < cartModel.getRowCount(); i++)
            total += Double.parseDouble(cartModel.getValueAt(i, 5).toString());
        lastTotal = total;
        totalLabel.setText(String.format("Total: Rs. %.2f", total));
    }

    // Each billing counter runs in a SwingWorker background thread.
    private void processBill(String counterName) {
        if (cartModel.getRowCount() == 0) {
            showError("Add at least one product to the bill.");
            return;
        }
        List<int[]> items = new ArrayList<>();
        for (int i = 0; i < cartModel.getRowCount(); i++)
            items.add(new int[]{(int) cartModel.getValueAt(i, 0),
                    (int) cartModel.getValueAt(i, 2)});

        JButton dummy = new JButton();
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<String, Void>() {
            protected String doInBackground() throws Exception {
                StringBuilder receipt = new StringBuilder();
                double subtotal = 0, discount = 0, grand = 0;
                // Validate all items first, then deduct stock under Inventory synchronization.
                synchronized (inventory) {
                    for (int[] item : items) {
                        Product p = inventory.find(item[0]);
                        if (p == null || item[1] <= 0 || item[1] > p.getQuantity())
                            throw new IllegalArgumentException("Stock changed. Please refresh and try again.");
                    }
                    int billNo = sales.nextBillNumber();
                    receipt.append("SUPERMARKET - CUSTOMER BILL\n");
                    receipt.append("Bill No: ").append(billNo).append("   ").append(counterName).append("\n");
                    receipt.append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))).append("\n");
                    receipt.append("------------------------------------------\n");
                    for (int[] item : items) {
                        Product p = inventory.find(item[0]);
                        double lineBefore = p.getPrice() * item[1];
                        double lineDiscount = p.getDiscountAmount(item[1]);
                        double lineTotal = p.getLineTotal(item[1]);
                        subtotal += lineBefore; discount += lineDiscount; grand += lineTotal;
                        inventory.deductStock(item[0], item[1]);
                        receipt.append(String.format("%-18s x%-3d Rs.%8.2f\n",
                                p.getName(), item[1], lineTotal));
                    }
                    receipt.append("------------------------------------------\n");
                    receipt.append(String.format("Subtotal:       Rs. %8.2f\n", subtotal));
                    receipt.append(String.format("Discount:       Rs. %8.2f\n", discount));
                    receipt.append(String.format("TOTAL:          Rs. %8.2f\n", grand));
                    receipt.append("Thank you! Visit again.\n");
                    String saved = LocalDateTime.now() + ", " + counterName + ", Subtotal="
                            + String.format("%.2f", subtotal) + ", Discount="
                            + String.format("%.2f", discount) + ", Total="
                            + String.format("%.2f", grand);
                    sales.record(saved);
                    inventory.save();
                }
                return receipt.toString();
            }
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    String receipt = get();
                    receiptArea.setText(receipt);
                    cartModel.setRowCount(0);
                    updateBillTotal();
                    refreshProducts();
                    statusLabel.setText(" Bill generated successfully at " + counterName + ".");
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    showError(cause.getMessage());
                }
            }
        }.execute();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Input / Operation Error",
                JOptionPane.ERROR_MESSAGE);
    }

    private static boolean login() {
        JTextField user = new JTextField("admin");
        JPasswordField pass = new JPasswordField();
        Object[] fields = {"Username:", user, "Password:", pass};
        int result = JOptionPane.showConfirmDialog(null, fields,
                "Supermarket Login", JOptionPane.OK_CANCEL_OPTION);
        return result == JOptionPane.OK_OPTION
                && "admin".equals(user.getText().trim())
                && "admin".equals(new String(pass.getPassword()));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            if (!login()) {
                JOptionPane.showMessageDialog(null, "Login cancelled or invalid credentials.");
                return;
            }
            new SupermarketSystem().setVisible(true);
        });
    }
}
