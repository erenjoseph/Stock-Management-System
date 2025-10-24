import java.util.UUID;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.*;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class StockInventoryManagement extends JFrame {

    static class SaleRecord {
        private String productId;
        private String productName;
        private int quantitySold;
        private double pricePerUnit;
        private java.time.LocalDate saleDate;

        public SaleRecord(String productId, String productName, int quantitySold, double pricePerUnit, java.time.LocalDate saleDate) {
            this.productId = productId;
            this.productName = productName;
            this.quantitySold = quantitySold;
            this.pricePerUnit = pricePerUnit;
            this.saleDate = saleDate;
        }

        public String getProductId() {
            return productId;
        }

        public String getProductName() {
            return productName;
        }

        public int getQuantitySold() {
            return quantitySold;
        }

        public double getPricePerUnit() {
            return pricePerUnit;
        }

        public java.time.LocalDate getSaleDate() {
            return saleDate;
        }

        @Override
        public String toString() {
            return String.format("Date: %s, Product ID: %s, Name: %s, Quantity: %d, Price/Unit: %.2f, Total: %.2f",
                    saleDate.toString(), productId, productName, quantitySold, pricePerUnit, (quantitySold * pricePerUnit));
        }
    }

    private Map<String, Product> products;
    private DefaultTableModel tableModel;
    private JTable productTable;
    private JTextField nameField, priceField, quantityField, expiryField;
    private JTextField productIdField;
    private JTextArea reportArea;
    private List<SaleRecord> salesRecords;

    public StockInventoryManagement() {
        setTitle("Stock & Inventory Management System");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        products = new HashMap<>();
        salesRecords = new ArrayList<>();
        initializeUI();
        startMonitoring();
    }

    private void initializeUI() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        add(mainPanel);

        JPanel inputPanel = new JPanel(new GridBagLayout());
        inputPanel.setBorder(BorderFactory.createTitledBorder("Product Information"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        inputPanel.add(new JLabel("Product ID:"), gbc);
        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        productIdField = new JTextField(20);
        productIdField.setEditable(false);
        inputPanel.add(productIdField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        inputPanel.add(new JLabel("Product Name:"), gbc);
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.weightx = 1.0;
        nameField = new JTextField(20);
        inputPanel.add(nameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0;
        inputPanel.add(new JLabel("Price:"), gbc);
        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.weightx = 1.0;
        priceField = new JTextField(20);
        inputPanel.add(priceField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0;
        inputPanel.add(new JLabel("Quantity:"), gbc);
        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.weightx = 1.0;
        quantityField = new JTextField(20);
        inputPanel.add(quantityField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0;
        inputPanel.add(new JLabel("Expiry Date (YYYY-MM-DD):"), gbc);
        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.weightx = 1.0;
        expiryField = new JTextField(20);
        inputPanel.add(expiryField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));

        JButton addButton = new JButton("Add Product");
        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addProduct();
            }
        });
        buttonPanel.add(addButton);

        JButton updateButton = new JButton("Update Stock");
        updateButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String productIdToUpdate = JOptionPane.showInputDialog(StockInventoryManagement.this,
                        "Enter Product ID to update stock:", "Update Stock", JOptionPane.QUESTION_MESSAGE);
                if (productIdToUpdate != null && !productIdToUpdate.trim().isEmpty()) {
                    String quantityChangeStr = JOptionPane.showInputDialog(StockInventoryManagement.this,
                            "Enter Quantity change (e.g., 5 for add, -3 for remove) for Product ID " + productIdToUpdate.trim() + ":", "Update Stock", JOptionPane.QUESTION_MESSAGE);
                    if (quantityChangeStr != null && !quantityChangeStr.trim().isEmpty()) {
                        try {
                            int quantityChange = Integer.parseInt(quantityChangeStr.trim());
                            updateStock(productIdToUpdate.trim(), quantityChange);
                        } catch (NumberFormatException ex) {
                            JOptionPane.showMessageDialog(StockInventoryManagement.this, "Invalid quantity change. Please enter a number.", "Input Error", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                }
            }
        });
        buttonPanel.add(updateButton);

        JButton searchButton = new JButton("Search Product");
        searchButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String searchInput = JOptionPane.showInputDialog(StockInventoryManagement.this,
                        "Enter Product Name or Product ID to search:", "Search Product", JOptionPane.QUESTION_MESSAGE);
                if (searchInput != null && !searchInput.trim().isEmpty()) {
                    searchProduct(searchInput.trim());
                }
            }
        });
        buttonPanel.add(searchButton);

        JButton sellButton = new JButton("Sell Product");
        sellButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String productNameToSell = JOptionPane.showInputDialog(StockInventoryManagement.this,
                        "Enter Product Name to sell:", "Sell Product", JOptionPane.QUESTION_MESSAGE);
                if (productNameToSell != null && !productNameToSell.trim().isEmpty()) {
                    String quantityStr = JOptionPane.showInputDialog(StockInventoryManagement.this,
                            "Enter Quantity to sell for " + productNameToSell.trim() + ":", "Sell Product", JOptionPane.QUESTION_MESSAGE);
                    if (quantityStr != null && !quantityStr.trim().isEmpty()) {
                        try {
                            int quantityToSell = Integer.parseInt(quantityStr.trim());
                            sellProduct(productNameToSell.trim(), quantityToSell);
                        } catch (NumberFormatException ex) {
                            JOptionPane.showMessageDialog(StockInventoryManagement.this, "Invalid quantity. Please enter a number.", "Input Error", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                }
            }
        });
        buttonPanel.add(sellButton);

        JButton generateReportFileButton = new JButton("Generate Sales Report");
        generateReportFileButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    generateSalesReportFile();
                } catch (IOException ex) {
                }
            }
        });
        buttonPanel.add(generateReportFileButton);

        JButton removeButton = new JButton("Remove Product");
        removeButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String productIdToRemove = JOptionPane.showInputDialog(StockInventoryManagement.this,
                        "Enter Product ID to remove:", "Remove Product", JOptionPane.QUESTION_MESSAGE);
                if (productIdToRemove != null && !productIdToRemove.trim().isEmpty()) {
                    removeProduct(productIdToRemove.trim());
                }
            }
        });
        buttonPanel.add(removeButton);

        inputPanel.add(buttonPanel, gbc);

        mainPanel.add(inputPanel, BorderLayout.NORTH);

        String[] columnNames = {"Product ID", "Name", "Price", "Quantity", "Expiry Date"};
        tableModel = new DefaultTableModel(columnNames, 0);
        productTable = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(productTable);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        reportArea = new JTextArea(10, 50);
        reportArea.setEditable(false);
        JScrollPane reportScrollPane = new JScrollPane(reportArea);
        reportScrollPane.setBorder(BorderFactory.createTitledBorder("Reports and Alerts"));
        mainPanel.add(reportScrollPane, BorderLayout.SOUTH);
    }

    private void addProduct() {
        try {
            String name = nameField.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            int quantity = Integer.parseInt(quantityField.getText().trim());
            String expiryDate = expiryField.getText().trim();

            if (name.isEmpty() || expiryDate.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Name and Expiry Date cannot be empty.", "Input Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (price <= 0 || quantity <= 0) {
                JOptionPane.showMessageDialog(this, "Price and Quantity must be positive.", "Input Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String productId;
            do {
                productId = UUID.randomUUID().toString().substring(0, 5).toUpperCase();
            } while (products.containsKey(productId));

            Product product = new Product(productId, name, price, quantity, expiryDate);
            products.put(productId, product);
            tableModel.addRow(new Object[]{productId, name, price, quantity, expiryDate});
            clearFields();
            generateReport();
            JOptionPane.showMessageDialog(this, "Product added successfully! Product ID: " + productId, "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid input for Price or Quantity. Please enter numeric values.", "Input Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "An unexpected error occurred: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateStock(String productId, int quantityChange) {
        try {
            Product product = products.get(productId);

            if (product == null) {
                JOptionPane.showMessageDialog(this, "Product not found with ID: " + productId, "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            int newQuantity = product.getQuantity() + quantityChange;
            if (newQuantity < 0) {
                JOptionPane.showMessageDialog(this, "Quantity cannot be negative. Current: " + product.getQuantity() + ", Change: " + quantityChange, "Input Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            product.setQuantity(newQuantity);
            updateTableRow(product.getProductId(), product);
            clearFields();
            generateReport();
            JOptionPane.showMessageDialog(this, "Stock for " + product.getName() + " updated successfully to " + newQuantity, "Update Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "An unexpected error occurred: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchProduct(String searchInput) {
        Product product = null;

        if (searchInput.matches("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")) {
            product = products.get(searchInput);
        }

        if (product == null) {
            for (Product p : products.values()) {
                if (p.getName().equalsIgnoreCase(searchInput)) {
                    product = p;
                    break;
                }
            }
        }

        if (product != null) {
            JOptionPane.showMessageDialog(this, "Product Found:\n" +
                    "Product ID: " + product.getProductId() + "\n" +
                    "Name: " + product.getName() + "\n" +
                    "Price: " + product.getPrice() + "\n" +
                    "Quantity: " + product.getQuantity() + "\n" +
                    "Expiry Date: " + product.getExpiryDate(), "Product Details", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Product not found.", "Search Result", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void sellProduct(String productNameToSell, int quantityToSell) {
        try {
            Product product = null;
            for (Product p : products.values()) {
                if (p.getName().equalsIgnoreCase(productNameToSell)) {
                    product = p;
                    break;
                }
            }

            if (product == null) {
                JOptionPane.showMessageDialog(this, "Product not found: " + productNameToSell, "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (quantityToSell <= 0) {
                JOptionPane.showMessageDialog(this, "Quantity to sell must be positive.", "Input Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (product.getQuantity() < quantityToSell) {
                JOptionPane.showMessageDialog(this, "Not enough stock to sell. Available: " + product.getQuantity(), "Stock Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            product.setQuantity(product.getQuantity() - quantityToSell);
            updateTableRow(product.getProductId(), product);

            salesRecords.add(new SaleRecord(product.getProductId(), product.getName(), quantityToSell, product.getPrice(), java.time.LocalDate.now()));

            clearFields();
            generateReport();
            JOptionPane.showMessageDialog(this, quantityToSell + " units of " + product.getName() + " sold successfully.", "Sale Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "An unexpected error occurred: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void generateSalesReportFile() throws IOException {
        if (salesRecords.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No sales records to generate a report.", "Report Generation", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Sales Report");
        int userSelection = fileChooser.showSaveDialog(this);

        if (userSelection == JFileChooser.APPROVE_OPTION) {
            java.io.File fileToSave = fileChooser.getSelectedFile();
            if (!fileToSave.getName().toLowerCase().endsWith(".txt")) {
                fileToSave = new java.io.File(fileToSave.getAbsolutePath() + ".txt");
            }

            try (FileWriter writer = new FileWriter(fileToSave)) {
                writer.write("--- Sales Report ---\n");
                writer.write("Report Date: " + java.time.LocalDate.now() + "\n\n");
                double totalRevenue = 0;
                for (SaleRecord record : salesRecords) {
                    writer.write(record.toString() + "\n");
                    totalRevenue += (record.getQuantitySold() * record.getPricePerUnit());
                }
                writer.write("\nTotal Revenue: " + String.format("%.2f", totalRevenue) + "\n");
                JOptionPane.showMessageDialog(this, "Sales report generated successfully to " + fileToSave.getAbsolutePath(), "Report Generation", JOptionPane.INFORMATION_MESSAGE);
            JOptionPane.showMessageDialog(this, "An unexpected error occurred: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void removeProduct(String productId) {
        try {
            Product product = products.remove(productId);
            if (product == null) {
                JOptionPane.showMessageDialog(this, "Product not found with ID: " + productId, "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Remove from table model
            for (int i = 0; i < tableModel.getRowCount(); i++) {
                if (tableModel.getValueAt(i, 0).equals(productId)) {
                    tableModel.removeRow(i);
                    break;
                }
            }
            generateReport();
            JOptionPane.showMessageDialog(this, "Product '" + product.getName() + "' (ID: " + productId + ") removed successfully.", "Removal Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "An unexpected error occurred during product removal: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateTableRow(String productId, Product updatedProduct) {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (tableModel.getValueAt(i, 0).equals(productId)) {
                tableModel.setValueAt(updatedProduct.getName(), i, 1);
                tableModel.setValueAt(updatedProduct.getPrice(), i, 2);
                tableModel.setValueAt(updatedProduct.getQuantity(), i, 3);
                tableModel.setValueAt(updatedProduct.getExpiryDate(), i, 4);
                tableModel.fireTableRowsUpdated(i, i);
                return;
            }
        }
    }

    private void clearFields() {
        productIdField.setText("");
        nameField.setText("");
        priceField.setText("");
        quantityField.setText("");
        expiryField.setText("");
    }

    private void generateReport() {
        StringBuilder report = new StringBuilder();
        report.append("--- Inventory Report ---\n");
        if (products.isEmpty()) {
            report.append("No products in inventory.\n");
        } else {
            for (Product product : products.values()) {
                report.append(String.format("Product ID: %s, Name: %s, Price: %.2f, Quantity: %d, Expiry: %s\n",
                        product.getProductId(), product.getName(), product.getPrice(), product.getQuantity(), product.getExpiryDate()));
            }
        }
        report.append("\n--- Alerts ---\n");
        checkLowStockAndExpiry(report);
        reportArea.setText(report.toString());
    }

    private void checkLowStockAndExpiry(StringBuilder report) {
        boolean hasAlerts = false;
        for (Product product : products.values()) {
            if (product.getQuantity() < 10) {
                report.append(String.format("LOW STOCK ALERT: %s (Product ID: %s, Quantity: %d)\n", product.getName(), product.getProductId(), product.getQuantity()));
                hasAlerts = true;
            }
            if (isNearExpiry(product.getExpiryDate())) {
                report.append(String.format("EXPIRY ALERT: %s (Product ID: %s, Expires: %s)\n", product.getName(), product.getProductId(), product.getExpiryDate()));
                hasAlerts = true;
            }
        }
        if (!hasAlerts) {
            report.append("No new alerts.\n");
        }
    }

    private boolean isNearExpiry(String expiryDateStr) {
        try {
            java.time.LocalDate expiryDate = java.time.LocalDate.parse(expiryDateStr);
            java.time.LocalDate today = java.time.LocalDate.now();
            return expiryDate.isBefore(today.plusDays(30));
        } catch (java.time.format.DateTimeParseException e) {
            System.err.println("Warning: Malformed expiry date string encountered: " + expiryDateStr + ". Error: " + e.getMessage());
            return false;
        }
    }

    private void startMonitoring() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(this::generateReport, 0, 1, TimeUnit.MINUTES);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new StockInventoryManagement().setVisible(true);
            }
        });
    }

    static class Product {
        private String productId;
        private String name;
        private double price;
        private int quantity;
        private String expiryDate;

        public Product(String productId, String name, double price, int quantity, String expiryDate) {
            this.productId = productId;
            this.name = name;
            this.price = price;
            this.quantity = quantity;
            this.expiryDate = expiryDate;
        }

        public String getProductId() {
            return productId;
        }

        public String getName() {
            return name;
        }

        public double getPrice() {
            return price;
        }

        public int getQuantity() {
            return quantity;
        }

        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }

        public String getExpiryDate() {
            return expiryDate;
        }
    }
}