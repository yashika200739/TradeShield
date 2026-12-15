
import java.util.List;
public class TablePrinter {
    public static void heading(String h){System.out.println("\n========== "+h+" ==========");}
    public static <T> void show(List<T> rows){if(rows.isEmpty())System.out.println("No records found."); else for(T row:rows)System.out.println(row);}
    public static void showProducts(List<Product> products){
        if(products.isEmpty()){System.out.println("No products found.");return;}
        for(int i=0;i<products.size();i++){
            Product product=products.get(i);
            System.out.println((i+1)+". "+product.getName()+" | "+product.getCategory()+" | Rs."+product.getPrice());
        }
    }
}
