public class MainMenu {
    private final Input in = new Input();
    public void start() {
        while (true) {
            try {
                TablePrinter.heading("WELCOME TO TRADESHIELD");
                System.out.println("1. Register customer\n2. Login\n0. Exit");
                int choice = in.number("Choose: ");
                switch (choice) {
                    case 1:
                        String name=in.text("Name: "); String email=in.text("Email: "); String password=in.text("Password: ");
                        Validator.notBlank(name); Validator.notBlank(email); Validator.notBlank(password); Database.register(name,email,password); System.out.println("Registered!"); break;
                    case 2:
                        User user=Database.login(in.text("Email: "),in.text("Password: "));
                        if(user==null) System.out.println("Incorrect credentials.");
                        else if(user.getRole().equals("ADMIN")) new AdminMenu(in).start();
                        else new CustomerMenu(in,user).start(); break;
                    case 0: return;
                    default: System.out.println("Invalid option.");
                }
            } catch(Exception e) { System.out.println("Error: "+e.getMessage()); }
        }
    }
}
