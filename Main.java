import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ShopManager manager = new ShopManager();
            new ShopWindow(manager).setVisible(true);
        });
    }
}