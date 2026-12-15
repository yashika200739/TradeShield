public class AdminMenu {
    private final Input in;
    public AdminMenu(Input in){this.in=in;}
    public void start(){while(true){try{
        TablePrinter.heading("ADMIN MENU");
        System.out.println("1. Products\n2. Add product\n3. View batches\n4. Add batch\n5. Restock batch\n6. Recall defective batch\n7. Affected customers/orders\n8. List recalls\n9. Review return/replacement\n0. Logout");
        int choice=in.number("Choose: ");
        switch(choice){
            case 1: TablePrinter.showProducts(Database.products()); break;
            case 2: String name=in.text("Name: "); String cat=in.text("Category: "); double price=in.decimal("Price: "); Validator.notBlank(name); Validator.notBlank(cat); Validator.price(price); Database.addProduct(name,cat,price); System.out.println("Product added."); break;
            case 3: TablePrinter.show(Database.batches()); break;
            case 4: java.util.ArrayList<Product> products=Database.products(); TablePrinter.showProducts(products); int productNumber=in.number("Select product number (0 to cancel): "); if(productNumber==0)break; if(productNumber<1||productNumber>products.size())throw new IllegalArgumentException("Select a product number from the list."); Product selectedProduct=products.get(productNumber-1); String code=in.text("Batch code: "); int qty=in.number("Initial stock: "); String expiry=in.text("Expiry date (yyyy-mm-dd): "); Validator.positive(qty); Validator.notBlank(code); Database.addBatch(selectedProduct.getId(),code,qty,java.sql.Date.valueOf(expiry)); System.out.println("Batch added."); break;
            case 5: int batchId=in.number("Batch ID: "); int add=in.number("Quantity to add: "); Validator.positive(add); Database.restock(batchId,add); System.out.println("Restocked."); break;
            case 6: int recallBatch=in.number("Batch ID: "); String reason=in.text("Defect reason: "); Validator.notBlank(reason); Database.recall(recallBatch,reason); System.out.println("Batch recalled. Future orders blocked."); TablePrinter.show(Database.affected(recallBatch)); break;
            case 7: TablePrinter.show(Database.affected(in.number("Batch ID: "))); break;
            case 8: TablePrinter.show(Database.recalls()); break;
            case 9: TablePrinter.show(Database.claims(0,true)); int id=in.number("Claim ID (0 to skip): "); if(id>0){int ans=in.number("1 Approve / 2 Reject: "); if(ans==1)Database.reviewClaim(id,"APPROVED"); else if(ans==2)Database.reviewClaim(id,"REJECTED"); else {System.out.println("Invalid choice.");break;} System.out.println("Updated.");} break;
            case 0: return;
            default: System.out.println("Invalid option.");
        }
    }catch(Exception e){System.out.println("Error: "+e.getMessage());}}}
}
