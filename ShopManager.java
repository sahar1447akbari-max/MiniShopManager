import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Scanner;

public class ShopManager {
    private static final String PRODUCTS_FILE = "products.txt";
    private static final String SALES_FILE = "sales.txt";
    private static final String LOG_FILE = "sales_log.txt";

    private ArrayList<Product> products = new ArrayList<>();
    private double totalRevenue = 0;
    private int totalItemsSold = 0;

    public ShopManager() {
        loadProducts();
        loadSales();
    }

    // ---------- getters ----------

    public ArrayList<Product> getProducts() {
        return products;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public int getTotalItemsSold() {
        return totalItemsSold;
    }

    public int countLowStock() {
        int count = 0;
        for (Product p : products) {
            if (p.isLowStock()) {
                count++;
            }
        }
        return count;
    }

    // ---------- product actions (return null if OK, or an error message) ----------

    public String addProduct(String name, String priceText, String quantityText) {
        name = name.trim();
        if (name.isEmpty()) {
            return "Name cannot be empty!";
        }
        if (name.contains(",")) {
            return "Name cannot contain a comma!";
        }
        for (Product p : products) {
            if (p.getName().equalsIgnoreCase(name)) {
                return "This product already exists!";
            }
        }
        double price;
        int quantity;
        try {
            price = Double.parseDouble(priceText.trim());
            quantity = Integer.parseInt(quantityText.trim());
        } catch (NumberFormatException e) {
            return "Please enter valid numbers! (quantity must be a whole number)";
        }
        if (price < 0 || quantity < 0) {
            return "Price and quantity cannot be negative!";
        }
        products.add(new Product(name, price, quantity));
        saveProducts();
        return null;
    }

    public String updateProduct(Product product, String priceText, String quantityText) {
        double price;
        int quantity;
        try {
            price = Double.parseDouble(priceText.trim());
            quantity = Integer.parseInt(quantityText.trim());
        } catch (NumberFormatException e) {
            return "Please enter valid numbers! (quantity must be a whole number)";
        }
        if (price < 0 || quantity < 0) {
            return "Price and quantity cannot be negative!";
        }
        product.setPrice(price);
        product.setQuantity(quantity);
        saveProducts();
        return null;
    }

    public String sellProduct(Product product, String amountText) {
        int amount;
        try {
            amount = Integer.parseInt(amountText.trim());
        } catch (NumberFormatException e) {
            return "Please enter a whole number!";
        }
        if (amount <= 0) {
            return "Amount must be positive!";
        }
        if (amount > product.getQuantity()) {
            return "Not enough stock!";
        }
        product.sell(amount);
        double total = amount * product.getPrice();
        totalRevenue += total;
        totalItemsSold += amount;
        saveProducts();
        saveSales();
        logSale(product.getName(), amount, total);
        return null;
    }

    public void deleteProduct(Product product) {
        products.remove(product);
        saveProducts();
    }

    // ---------- reports and backup ----------

    public ArrayList<String> getRecentSales(int max) {
        ArrayList<String> lines = new ArrayList<>();
        File file = new File(LOG_FILE);
        if (!file.exists()) {
            return lines;
        }
        ArrayList<String> all = new ArrayList<>();
        try (Scanner reader = new Scanner(file)) {
            while (reader.hasNextLine()) {
                all.add(reader.nextLine());
            }
        } catch (Exception e) {
            return lines;
        }
        for (int i = all.size() - 1; i >= 0 && lines.size() < max; i--) {
            lines.add(all.get(i));
        }
        return lines;
    }

    public String backup() {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        File dir = new File("backup_" + stamp);
        dir.mkdirs();
        String[] names = {PRODUCTS_FILE, SALES_FILE, LOG_FILE};
        int copied = 0;
        try {
            for (String name : names) {
                File source = new File(name);
                if (source.exists()) {
                    Files.copy(source.toPath(), new File(dir, name).toPath(),
                            StandardCopyOption.REPLACE_EXISTING);
                    copied++;
                }
            }
        } catch (IOException e) {
            return "Backup failed!";
        }
        return "Backup done! " + copied + " file(s) saved in folder:\n" + dir.getName();
    }

    // ---------- file saving and loading ----------

    private void saveProducts() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(PRODUCTS_FILE))) {
            for (Product p : products) {
                writer.println(p.getName() + "," + p.getPrice() + "," + p.getQuantity());
            }
        } catch (IOException e) {
            System.out.println("Could not save products!");
        }
    }

    private void loadProducts() {
        File file = new File(PRODUCTS_FILE);
        if (!file.exists()) {
            return;
        }
        try (Scanner reader = new Scanner(file)) {
            while (reader.hasNextLine()) {
                String[] parts = reader.nextLine().split(",");
                if (parts.length == 3) {
                    products.add(new Product(parts[0],
                            Double.parseDouble(parts[1]),
                            Integer.parseInt(parts[2])));
                }
            }
        } catch (Exception e) {
            System.out.println("Could not load products!");
        }
    }

    private void saveSales() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(SALES_FILE))) {
            writer.println(totalItemsSold + "," + totalRevenue);
        } catch (IOException e) {
            System.out.println("Could not save sales!");
        }
    }

    private void loadSales() {
        File file = new File(SALES_FILE);
        if (!file.exists()) {
            return;
        }
        try (Scanner reader = new Scanner(file)) {
            if (reader.hasNextLine()) {
                String[] parts = reader.nextLine().split(",");
                if (parts.length == 2) {
                    totalItemsSold = Integer.parseInt(parts[0]);
                    totalRevenue = Double.parseDouble(parts[1]);
                }
            }
        } catch (Exception e) {
            System.out.println("Could not load sales!");
        }
    }

    private void logSale(String name, int amount, double total) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        try (PrintWriter writer = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            writer.println(time + "," + name + "," + amount + "," + total);
        } catch (IOException e) {
            System.out.println("Could not write the sales log!");
        }
    }
}