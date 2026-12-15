public class Main {
    public static void main(String[] args) {
        try { Database.createSchema(); new MainMenu().start(); }
        catch (Exception e) { System.out.println("Could not start TradeShield. Check .env, MySQL, and the schema."); }
    }
}
