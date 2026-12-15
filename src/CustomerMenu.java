public class CustomerMenu {
    private final Input in; private final User user;
    public CustomerMenu(Input in,User user){this.in=in;this.user=user;}
    public void start(){while(true){try{
        TablePrinter.heading("CUSTOMER: "+user.getName());
        System.out.println("1. Browse products\n2. View batches\n3. Buy product from batch\n4. My orders\n5. View bill\n6. Request return/replacement\n7. My claims\n0. Logout");
        int choice=in.number("Choose: ");
        switch(choice){
            case 1: TablePrinter.showProducts(Database.products()); break;
            case 2: TablePrinter.show(Database.batches()); break;
            case 3: Product product=chooseProduct(); if(product==null)break; java.util.ArrayList<Batch> available=Database.availableBatches(product.getId()); TablePrinter.show(available); if(available.isEmpty())break; int batch=in.number("Batch ID (0 to cancel): "); if(batch==0)break; int qty=in.number("Quantity: "); placeOrder(batch,qty); break;
            case 4: TablePrinter.show(Database.orders(user.getId())); TablePrinter.heading("YOUR ORDER ITEMS"); TablePrinter.show(Database.items(user.getId())); break;
            case 5: Invoice invoice=Database.invoice(in.number("Order ID: "),user.getId()); if(invoice==null)System.out.println("Invoice not found for your account."); else InvoicePrinter.print(invoice); break;
            case 6: TablePrinter.show(Database.items(user.getId())); int item=in.number("Order item ID: "); int kind=in.number("1 Return / 2 Replacement: "); if(kind!=1&&kind!=2){System.out.println("Invalid type.");break;} String reason=in.text("Reason: "); Validator.notBlank(reason); Database.claim(item,user.getId(),kind==1?"RETURN":"REPLACEMENT",reason); System.out.println("Claim submitted."); break;
            case 7: TablePrinter.show(Database.claims(user.getId(),false)); break;
            case 0: return;
            default: System.out.println("Invalid option.");
        }
    }catch(Exception e){System.out.println("Error: "+e.getMessage());}}}

    int placeOrder(int batchId, int quantity) throws Exception {
        Validator.positive(quantity);
        int orderId = Database.buy(user.getId(), batchId, quantity);
        System.out.println("Order placed! Order #" + orderId);
        return orderId;
    }

    private Product chooseProduct() throws Exception {
        java.util.ArrayList<Product> products = Database.products();
        TablePrinter.showProducts(products);
        int productNumber = in.number("Select product number to buy (0 to cancel): ");
        if (productNumber == 0) return null;
        if (productNumber < 1 || productNumber > products.size()) {
            System.out.println("Select a product number from the list.");
            return null;
        }
        return products.get(productNumber - 1);
    }
}
