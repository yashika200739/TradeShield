import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;

public class Database {
    private static String setting(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null) {
            try (BufferedReader reader = new BufferedReader(new FileReader(".env"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith(key + "=")) { value = line.substring(key.length() + 1).trim(); break; }
                }
            } catch (IOException ignored) { }
        }
        if ((value == null || value.trim().length() == 0) && "DB_USER".equals(key)) {
            value = System.getenv("DB_USERNAME");
            if (value == null) value = readEnv("DB_USERNAME");
        }
        if ((value == null || value.trim().length() == 0) && "DB_USERNAME".equals(key)) {
            value = System.getenv("DB_USER");
            if (value == null) value = readEnv("DB_USER");
        }
        if (value == null || value.trim().length() == 0) value = fallback;
        return value.trim();
    }
    private static String readEnv(String key) {
        try (BufferedReader reader = new BufferedReader(new FileReader(".env"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith(key + "=")) return line.substring(key.length() + 1).trim();
            }
        } catch (IOException ignored) { }
        return null;
    }
    public static Connection connect() throws SQLException {
        String defaultUrl = "jdbc:mysql://" + setting("DB_HOST", "localhost") + ":"
                + setting("DB_PORT", "3306") + "/" + setting("DB_NAME", "tradeshield_db")
                + "?serverTimezone=UTC";
        String url = setting("DB_URL", defaultUrl);
        String username = setting("DB_USER", "root");
        String password = setting("DB_PASSWORD", "");
        return DriverManager.getConnection(url, username, password);
    }
    public static void createSchema() throws SQLException {
        try (Connection c=connect(); Statement s=c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS users (id INT NOT NULL AUTO_INCREMENT, name VARCHAR(100) NOT NULL, email VARCHAR(255) NOT NULL, password VARCHAR(255) NOT NULL, role VARCHAR(50) NOT NULL, PRIMARY KEY (id), UNIQUE KEY uq_users_email (email)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS products (id INT NOT NULL AUTO_INCREMENT, name VARCHAR(150) NOT NULL, category VARCHAR(100) NOT NULL, price DECIMAL(12,2) NOT NULL, PRIMARY KEY (id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS batches (id INT NOT NULL AUTO_INCREMENT, product_id INT NOT NULL, code VARCHAR(100) NOT NULL, quantity INT NOT NULL, recalled TINYINT NOT NULL DEFAULT 0, expiry_date DATE NULL, PRIMARY KEY (id), UNIQUE KEY uq_batches_code (code), FOREIGN KEY (product_id) REFERENCES products(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            ensureExpiryDateColumn(c);
            s.executeUpdate("CREATE TABLE IF NOT EXISTS orders (id INT NOT NULL AUTO_INCREMENT, user_id INT NOT NULL, total DECIMAL(12,2) NOT NULL, created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id), FOREIGN KEY (user_id) REFERENCES users(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS order_items (id INT NOT NULL AUTO_INCREMENT, order_id INT NOT NULL, batch_id INT NOT NULL, quantity INT NOT NULL, price DECIMAL(12,2) NOT NULL, PRIMARY KEY (id), FOREIGN KEY (order_id) REFERENCES orders(id), FOREIGN KEY (batch_id) REFERENCES batches(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS claims (id INT NOT NULL AUTO_INCREMENT, item_id INT NOT NULL, user_id INT NOT NULL, type VARCHAR(50) NOT NULL, reason TEXT NOT NULL, status VARCHAR(50) NOT NULL DEFAULT 'PENDING', PRIMARY KEY (id), FOREIGN KEY (item_id) REFERENCES order_items(id), FOREIGN KEY (user_id) REFERENCES users(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS recalls (id INT NOT NULL AUTO_INCREMENT, batch_id INT NOT NULL, reason TEXT NOT NULL, PRIMARY KEY (id), UNIQUE KEY uq_recalls_batch (batch_id), FOREIGN KEY (batch_id) REFERENCES batches(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        }
    }
    private static void ensureExpiryDateColumn(Connection connection) throws SQLException {
        boolean found = false;
        try (ResultSet columns = connection.getMetaData().getColumns(null, null, "batches", "expiry_date")) {
            found = columns.next();
        }
        if (!found) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE batches ADD COLUMN expiry_date DATE NULL");
            }
        }
    }
    public static User login(String email,String password) throws SQLException { try(Connection c=connect(); PreparedStatement p=c.prepareStatement("SELECT id,name,email,role FROM users WHERE email=? AND password=?")){p.setString(1,email);p.setString(2,password);try(ResultSet r=p.executeQuery()){if(r.next())return new User(r.getInt(1),r.getString(2),r.getString(3),r.getString(4));}}return null; }
    public static void register(String name,String email,String password) throws SQLException { try(Connection c=connect();PreparedStatement p=c.prepareStatement("INSERT INTO users(name,email,password,role) VALUES(?,?,?,'CUSTOMER')")){p.setString(1,name);p.setString(2,email);p.setString(3,password);p.executeUpdate();} }
    public static ArrayList<Product> products() throws SQLException { ArrayList<Product> a=new ArrayList<Product>();try(Connection c=connect();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT * FROM products ORDER BY id")){while(r.next())a.add(new Product(r.getInt("id"),r.getString("name"),r.getString("category"),r.getDouble("price")));}return a; }
    public static void addProduct(String n,String cat,double price) throws SQLException {try(Connection c=connect();PreparedStatement p=c.prepareStatement("INSERT INTO products(name,category,price) VALUES(?,?,?)")){p.setString(1,n);p.setString(2,cat);p.setDouble(3,price);p.executeUpdate();}}
    public static ArrayList<Batch> batches() throws SQLException {ArrayList<Batch>a=new ArrayList<Batch>();try(Connection c=connect();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT * FROM batches ORDER BY id")){while(r.next())a.add(new Batch(r.getInt("id"),r.getInt("product_id"),r.getString("code"),r.getInt("quantity"),r.getInt("recalled")==1,r.getDate("expiry_date")));}return a;}
    public static ArrayList<Batch> availableBatches(int productId) throws SQLException {ArrayList<Batch>a=new ArrayList<Batch>();String sql="SELECT id,product_id,code,quantity,recalled,expiry_date FROM batches WHERE product_id=? AND quantity>0 AND recalled=0 AND (expiry_date IS NULL OR expiry_date>=CURRENT_DATE) ORDER BY id";try(Connection c=connect();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,productId);try(ResultSet r=p.executeQuery()){while(r.next())a.add(new Batch(r.getInt("id"),r.getInt("product_id"),r.getString("code"),r.getInt("quantity"),r.getInt("recalled")==1,r.getDate("expiry_date")));}}return a;}
    public static void addBatch(int product,String code,int qty,java.sql.Date expiryDate) throws SQLException {if(expiryDate==null||expiryDate.before(new java.sql.Date(System.currentTimeMillis())))throw new SQLException("Expiry date must be today or later.");try(Connection c=connect();PreparedStatement p=c.prepareStatement("INSERT INTO batches(product_id,code,quantity,expiry_date) VALUES(?,?,?,?)")){p.setInt(1,product);p.setString(2,code);p.setInt(3,qty);p.setDate(4,expiryDate);p.executeUpdate();}}
    public static void restock(int id,int qty)throws SQLException {try(Connection c=connect();PreparedStatement p=c.prepareStatement("UPDATE batches SET quantity=quantity+? WHERE id=? AND recalled=0")){p.setInt(1,qty);p.setInt(2,id);if(p.executeUpdate()==0)throw new SQLException("Batch not found or recalled.");}}
    public static int buy(int uid,int bid,int qty)throws Exception {Validator.positive(qty);try(Connection c=connect()){c.setAutoCommit(false);try{double price;int remaining;try(PreparedStatement p=c.prepareStatement("SELECT p.price,b.quantity FROM batches b JOIN products p ON b.product_id=p.id WHERE b.id=? AND b.recalled=0 AND b.quantity>0 AND (b.expiry_date IS NULL OR b.expiry_date>=CURRENT_DATE)")){p.setInt(1,bid);try(ResultSet r=p.executeQuery()){if(!r.next())throw new StockException("Batch not found, expired, recalled, or out of stock.");price=r.getDouble(1);remaining=r.getInt(2);}}if(qty>remaining)throw new StockException("Only "+remaining+" items left.");try(PreparedStatement p=c.prepareStatement("UPDATE batches SET quantity=quantity-? WHERE id=? AND recalled=0 AND quantity>=? AND (expiry_date IS NULL OR expiry_date>=CURRENT_DATE)")){p.setInt(1,qty);p.setInt(2,bid);p.setInt(3,qty);if(p.executeUpdate()!=1)throw new StockException("Not enough stock or batch expired.");}int order;try(PreparedStatement p=c.prepareStatement("INSERT INTO orders(user_id,total) VALUES(?,?)",Statement.RETURN_GENERATED_KEYS)){p.setInt(1,uid);p.setDouble(2,qty*price);p.executeUpdate();try(ResultSet r=p.getGeneratedKeys()){r.next();order=r.getInt(1);}}try(PreparedStatement p=c.prepareStatement("INSERT INTO order_items(order_id,batch_id,quantity,price) VALUES(?,?,?,?)")){p.setInt(1,order);p.setInt(2,bid);p.setInt(3,qty);p.setDouble(4,price);p.executeUpdate();}c.commit();return order;}catch(Exception e){c.rollback();throw e;}}}
    public static ArrayList<Order> orders(int uid)throws SQLException {ArrayList<Order>a=new ArrayList<Order>();try(Connection c=connect();PreparedStatement p=c.prepareStatement("SELECT id,user_id,total FROM orders WHERE user_id=? ORDER BY id DESC")){p.setInt(1,uid);try(ResultSet r=p.executeQuery()){while(r.next())a.add(new Order(r.getInt(1),r.getInt(2),r.getDouble(3)));}}return a;}
    public static ArrayList<OrderItem> items(int uid)throws SQLException {ArrayList<OrderItem>a=new ArrayList<OrderItem>();try(Connection c=connect();PreparedStatement p=c.prepareStatement("SELECT i.id,i.order_id,i.batch_id,i.quantity,i.price FROM order_items i JOIN orders o ON i.order_id=o.id WHERE o.user_id=? ORDER BY i.id DESC")){p.setInt(1,uid);try(ResultSet r=p.executeQuery()){while(r.next())a.add(new OrderItem(r.getInt(1),r.getInt(2),r.getInt(3),r.getInt(4),r.getDouble(5)));}}return a;}
    public static Invoice invoice(int oid,int uid)throws SQLException {try(Connection c=connect();PreparedStatement p=c.prepareStatement("SELECT total FROM orders WHERE id=? AND user_id=?")){p.setInt(1,oid);p.setInt(2,uid);try(ResultSet r=p.executeQuery()){return r.next()?new Invoice(oid,r.getDouble(1)):null;}}}
    public static void claim(int item,int uid,String type,String reason)throws SQLException {String sql="INSERT INTO claims(item_id,user_id,type,reason) SELECT i.id,?,?,? FROM order_items i JOIN orders o ON i.order_id=o.id WHERE i.id=? AND o.user_id=?";try(Connection c=connect();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,uid);p.setString(2,type);p.setString(3,reason);p.setInt(4,item);p.setInt(5,uid);if(p.executeUpdate()==0)throw new SQLException("Order item does not belong to you.");}}
    public static ArrayList<ReturnRequest> claims(int uid,boolean all)throws SQLException {ArrayList<ReturnRequest>a=new ArrayList<ReturnRequest>();String sql=all?"SELECT * FROM claims ORDER BY id DESC":"SELECT * FROM claims WHERE user_id=? ORDER BY id DESC";try(Connection c=connect();PreparedStatement p=c.prepareStatement(sql)){if(!all)p.setInt(1,uid);try(ResultSet r=p.executeQuery()){while(r.next())a.add(new ReturnRequest(r.getInt("id"),r.getInt("item_id"),r.getString("type"),r.getString("reason"),r.getString("status")));}}return a;}
    public static void reviewClaim(int id,String status)throws SQLException {try(Connection c=connect();PreparedStatement p=c.prepareStatement("UPDATE claims SET status=? WHERE id=? AND status='PENDING'")){p.setString(1,status);p.setInt(2,id);if(p.executeUpdate()==0)throw new SQLException("Pending claim not found.");}}
    public static void recall(int id,String reason)throws SQLException {try(Connection c=connect()){c.setAutoCommit(false);try(PreparedStatement p=c.prepareStatement("UPDATE batches SET recalled=1 WHERE id=? AND recalled=0")){p.setInt(1,id);if(p.executeUpdate()==0)throw new SQLException("Batch missing or already recalled.");}try(PreparedStatement p=c.prepareStatement("INSERT INTO recalls(batch_id,reason) VALUES(?,?)")){p.setInt(1,id);p.setString(2,reason);p.executeUpdate();}c.commit();}}
    public static ArrayList<Recall> recalls()throws SQLException {ArrayList<Recall>a=new ArrayList<Recall>();try(Connection c=connect();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT * FROM recalls ORDER BY id DESC")){while(r.next())a.add(new Recall(r.getInt("id"),r.getInt("batch_id"),r.getString("reason")));}return a;}
    public static ArrayList<AffectedOrder> affected(int batch)throws SQLException {ArrayList<AffectedOrder>a=new ArrayList<AffectedOrder>();String sql="SELECT DISTINCT o.id,u.name,u.email,i.quantity FROM order_items i JOIN orders o ON i.order_id=o.id JOIN users u ON o.user_id=u.id WHERE i.batch_id=? ORDER BY o.id";try(Connection c=connect();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,batch);try(ResultSet r=p.executeQuery()){while(r.next())a.add(new AffectedOrder(r.getInt(1),r.getString(2),r.getString(3),r.getInt(4)));}}return a;}
}
