
public class Batch {
    private int id, productId, quantity; private String code; private boolean recalled; private java.sql.Date expiryDate;
    public Batch(int id,int productId,String code,int quantity,boolean recalled,java.sql.Date expiryDate){this.id=id;this.productId=productId;this.code=code;this.quantity=quantity;this.recalled=recalled;this.expiryDate=expiryDate;}
    public int getId(){return id;} public int getProductId(){return productId;} public String getCode(){return code;} public int getQuantity(){return quantity;}
    public boolean isRecalled(){return recalled;} public java.sql.Date getExpiryDate(){return expiryDate;}
    public String toString(){return id+" | Product #"+productId+" | "+code+" | Stock: "+quantity+" | Expiry: "+(expiryDate==null?"Not set":expiryDate)+" | "+(recalled?"RECALLED":"ACTIVE");}
}
