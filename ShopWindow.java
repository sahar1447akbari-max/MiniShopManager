import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;

public class ShopWindow extends JFrame {
    private ShopManager manager;
    private DefaultTableModel tableModel;
    private JTable table;
    private JTextField searchField;
    private JLabel statusLabel;
    private ArrayList<Product> shown = new ArrayList<>();

    public ShopWindow(ShopManager manager) {
        this.manager = manager;

        setTitle("Mini Shop Manager");
        setSize(850, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        buildTable();
        buildSearchPanel();
        buildBottomPanel();
        refreshTable();
    }

    // ---------- building the window ----------

    private void buildTable() {
        String[] columns = {"Name", "Price", "Quantity"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setForeground(Color.BLACK);
                    if (row < shown.size() && shown.get(row).isLowStock()) {
                        c.setBackground(new Color(255, 215, 215));
                    } else {
                        c.setBackground(Color.WHITE);
                    }
                }
                return c;
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private void buildSearchPanel() {
        searchField = new JTextField();
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshTable(); }
            public void removeUpdate(DocumentEvent e) { refreshTable(); }
            public void changedUpdate(DocumentEvent e) { refreshTable(); }
        });
        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        topPanel.add(new JLabel("Search: "), BorderLayout.WEST);
        topPanel.add(searchField, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);
    }

    private void buildBottomPanel() {
        JButton addButton = new JButton("Add product");
        JButton editButton = new JButton("Edit selected");
        JButton sellButton = new JButton("Sell selected");
        JButton deleteButton = new JButton("Delete selected");
        JButton reportButton = new JButton("Sales report");
        JButton backupButton = new JButton("Backup");

        addButton.addActionListener(e -> showProductForm(null));
        editButton.addActionListener(e -> editProduct());
        sellButton.addActionListener(e -> sellProduct());
        deleteButton.addActionListener(e -> deleteProduct());
        reportButton.addActionListener(e -> showReport());
        backupButton.addActionListener(e -> backupData());

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(sellButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(reportButton);
        buttonPanel.add(backupButton);

        statusLabel = new JLabel(" ");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 6, 8));

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(buttonPanel, BorderLayout.CENTER);
        bottomPanel.add(statusLabel, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    // ---------- button actions ----------

    private Product getSelectedProduct() {
        int row = table.getSelectedRow();
        if (row == -1 || row >= shown.size()) {
            JOptionPane.showMessageDialog(this, "Please select a product first.");
            return null;
        }
        return shown.get(row);
    }

    // One form window for both Add (existing == null) and Edit.
    // The entries are checked when the user clicks OK.
    private void showProductForm(Product existing) {
        boolean editing = (existing != null);

        JTextField nameField = new JTextField(editing ? existing.getName() : "", 15);
        JTextField priceField = new JTextField(editing ? String.valueOf(existing.getPrice()) : "", 15);
        JTextField quantityField = new JTextField(editing ? String.valueOf(existing.getQuantity()) : "", 15);
        nameField.setEditable(!editing);

        JPanel panel = new JPanel(new GridLayout(3, 2, 6, 6));
        panel.add(new JLabel("Name:"));
        panel.add(nameField);
        panel.add(new JLabel("Price:"));
        panel.add(priceField);
        panel.add(new JLabel("Quantity:"));
        panel.add(quantityField);

        String title = editing ? "Edit product" : "Add product";
        while (true) {
            int result = JOptionPane.showConfirmDialog(this, panel, title,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) {
                return;
            }
            String error;
            if (editing) {
                error = manager.updateProduct(existing, priceField.getText(), quantityField.getText());
            } else {
                error = manager.addProduct(nameField.getText(), priceField.getText(), quantityField.getText());
            }
            if (error == null) {
                refreshTable();
                return;
            }
            JOptionPane.showMessageDialog(this, error);
        }
    }

    private void editProduct() {
        Product p = getSelectedProduct();
        if (p != null) {
            showProductForm(p);
        }
    }

    private void sellProduct() {
        Product p = getSelectedProduct();
        if (p == null) {
            return;
        }
        String amountText = JOptionPane.showInputDialog(this, "Amount to sell of " + p.getName() + ":");
        if (amountText == null) {
            return;
        }
        String error = manager.sellProduct(p, amountText);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error);
            return;
        }
        refreshTable();
        if (p.isLowStock()) {
            JOptionPane.showMessageDialog(this,
                    "Warning: low stock for " + p.getName() + " (" + p.getQuantity() + " left)!");
        }
    }

    private void deleteProduct() {
        Product p = getSelectedProduct();
        if (p == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete " + p.getName() + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            manager.deleteProduct(p);
            refreshTable();
        }
    }

    private void showReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("Items sold: ").append(manager.getTotalItemsSold()).append("\n");
        sb.append(String.format("Total revenue: %.2f%n%n", manager.getTotalRevenue()));
        sb.append("Recent sales (date, product, amount, total):\n");

        ArrayList<String> recent = manager.getRecentSales(15);
        if (recent.isEmpty()) {
            sb.append("No sales recorded yet.\n");
        } else {
            for (String line : recent) {
                sb.append(line).append("\n");
            }
        }

        JTextArea area = new JTextArea(sb.toString(), 18, 45);
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
                "Sales Report", JOptionPane.INFORMATION_MESSAGE);
    }

    private void backupData() {
        JOptionPane.showMessageDialog(this, manager.backup());
    }

    // ---------- updating the screen ----------

    private void refreshTable() {
        String filter = searchField.getText().trim().toLowerCase();
        shown.clear();
        tableModel.setRowCount(0);
        for (Product p : manager.getProducts()) {
            if (filter.isEmpty() || p.getName().toLowerCase().contains(filter)) {
                shown.add(p);
                tableModel.addRow(new Object[]{p.getName(), p.getPrice(), p.getQuantity()});
            }
        }
        statusLabel.setText(String.format("Products: %d  |  Low stock: %d  |  Items sold: %d  |  Revenue: %.2f",
                manager.getProducts().size(), manager.countLowStock(),
                manager.getTotalItemsSold(), manager.getTotalRevenue()));
    }
}