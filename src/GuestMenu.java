import java.util.ArrayList;

public class GuestMenu {
    private final Input in;
    private final MainMenu mainMenu;

    public GuestMenu(Input in, MainMenu mainMenu) {
        this.in = in;
        this.mainMenu = mainMenu;
    }

    public void start() {
        while (true) {
            try {
                TablePrinter.heading("GUEST PRODUCT BROWSING");
                TablePrinter.show(Database.products());
                int productId = in.number("Product ID to view available stock (0 to return): ");
                if (productId == 0) return;

                ArrayList<Batch> available = Database.availableBatches(productId);
                if (available.isEmpty()) {
                    System.out.println("No available, non-expired stock for that product.");
                    continue;
                }
                TablePrinter.heading("AVAILABLE NON-EXPIRED BATCHES");
                TablePrinter.show(available);
                int batchId = in.number("Batch ID to buy (0 to choose another product): ");
                if (batchId == 0) continue;

                Batch selected = findBatch(available, batchId);
                if (selected == null) {
                    System.out.println("Choose a batch listed above.");
                    continue;
                }
                int quantity = in.number("Quantity (0 to cancel): ");
                if (quantity == 0) continue;
                Validator.positive(quantity);
                if (quantity > selected.getQuantity()) {
                    System.out.println("Only " + selected.getQuantity() + " items are available.");
                    continue;
                }

                // Keep the selected product, batch, and quantity in this menu
                // while the visitor signs in or creates an account.
                User user = mainMenu.authenticateForCheckout();
                if (user == null) continue;
                if (!"CUSTOMER".equals(user.getRole())) {
                    System.out.println("Admin accounts cannot place customer orders.");
                    continue;
                }
                new CustomerMenu(in, user).placeOrder(batchId, quantity);
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private Batch findBatch(ArrayList<Batch> batches, int batchId) {
        for (Batch batch : batches) {
            if (batch.getId() == batchId) return batch;
        }
        return null;
    }
}
