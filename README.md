# TradeShield

TradeShield is a Java console application that uses JDBC with MySQL. All Java source files are directly in `src/` and use the default package. SQL and connection handling are in `Database.java`.

## VS Code setup

1. Install a JDK and the VS Code Extension Pack for Java.
2. Put the MySQL Connector/J `.jar` in the project `lib/` folder.
3. Open this project folder in VS Code. Press F5 and select **TradeShield**.
4. The root `.env` is prefilled with the local MySQL URL and credentials. Change `DB_PASSWORD` if your local MySQL root account uses a different password. The app accepts these keys as environment variables too:

   ```properties
   DB_URL=jdbc:mysql://localhost:3306/tradeshield_db?serverTimezone=UTC
   DB_USER=root
   DB_PASSWORD=APNA_MYSQL_PASSWORD
   ```

5. Create the database, then run `database/schema.sql` and `database/seed-demo.sql` in MySQL Workbench. To add the expanded demo catalog to an existing database, simply rerun `database/seed-demo.sql`; it adds missing products and batches without resetting data or changing matching existing rows.

## Compile and run from PowerShell

From the project root:

```powershell
$sources = Get-ChildItem src -Filter *.java | ForEach-Object { $_.FullName }
javac -cp ".;lib/*" -d . $sources
java -cp ".;lib/*" Main
```

When no `.env` or environment values are available, the connection falls back to `localhost:3306/tradeshield_db`, user `root`, and the password shown above. The source uses Java 8 language features and can be checked with JDK 9 or later by adding `--release 8` to the `javac` command. The application creates missing tables at startup. It does not create a demo administrator or catalog automatically. Register a user, then promote the account in Workbench if needed:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'the_registered_email';
```

The schema is in `database/schema.sql`; sample catalog data is in `database/seed-demo.sql`.
To remove products left by the previous larger demo catalog, run `database/cleanup-extra-demo.sql`. It removes unpurchased seeded batches and products by primary-key ID, preserving any rows needed by order history.

At startup, choose **Browse products (Guest Mode)** to inspect products and available batches without signing in. Checkout prompts for login or signup and continues with the chosen batch and quantity. Admins must enter new batch expiry dates in `yyyy-mm-dd` format. The schema script and application startup both migrate older databases to add `expiry_date`. Older batch rows migrated without an expiry date are treated as having no recorded expiry; the guest catalog excludes rows whose recorded expiry date has passed.
