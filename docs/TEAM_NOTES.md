# Team notes

## 1. Do this first (15 minutes)

1. `cp config/database.properties.example config/database.properties`, enter your MySQL user and password.
2. `mvn clean javafx:run`. You should get the splash screen, "Database created with demo data", then role selection.
3. Look at the console for this line: `[POS] Hibernate could not start (...). Falling back to JDBC DAOs.`
   - **Not there:** Hibernate is working for branches, categories, products and vendors. 
   - **There:** the app still runs completely, but it is using the JDBC twins. Read the error after "could not start" and fix it, because the rubric and the proposal say Hibernate is used. Typical causes: wrong MySQL credentials in the properties file, or a corrupted Maven download (`mvn clean` and retry).
4. `mvn test`: 110 tests should pass without a database.
5. Fill in what only you know: GitHub links and the demo video link in `README.md`, course name and instructor if the TA expects them in the README.

## 2. Why the TA rejected the MVC version, and what changed

Facts from the old code, useful for the "Learning outcomes" slide:

- Controllers talked to the database themselves. Four of the 21 controllers imported `java.sql` and ran SQL (for example `cashier_login` runs `SELECT * FROM Cashier WHERE username = ? AND password = ?` inside the controller).
- There was no business layer: validation, stock rules and totals were inside controllers.
- Passwords were compared as plain text; there was no hashing library in the project.
- One table and one DAO per user type, so the same code was copied three times.
- No unit tests, and everything depended on a live MySQL.

What the layered version does about it: SQL only in `data`, rules only in `business`, JavaFX only in `presentation`, one `app_user` table with a role column, BCrypt, 110 tests that run without a database, and a test that fails if a layer breaks the rules.

## 3. Questions you should be able to answer

**Overview and layers**
- *Difference between MVC and your layered architecture?* MVC splits the UI into model/view/controller, but nothing stops a controller from running SQL. Layers are about dependency direction: UI → business → data, each only through interfaces. The layering test enforces it.
- *What does each layer do?* See `docs/ARCHITECTURE.md` section 1.
- *Why do controllers not call DAOs?* Business rules (permissions, stock, discount) would be skipped or duplicated. Services are the only entry to the data.
- *Walk me through "checkout".* Section 2 of `docs/ARCHITECTURE.md`. Be able to point at the file for every arrow.
- *Where is the transaction started and why there?* In `SaleServiceImpl.checkout` through `TransactionManager.execute`. The business operation decides what must be atomic; the DAOs only join it.

**Patterns and SOLID**
- *Which patterns and where?* DAO, Singleton, Factory, Observer. Table in `docs/ARCHITECTURE.md` section 3.
- *Why is `DAOFactory` a Singleton and `UserFactory` static?* One set of shared DAOs/configuration; `UserFactory` has no state.
- *Show Observer working.* Cashier screen listens to `StockUpdatedEvent`; two screens open (for example, an operator restocks in one window while a cashier is open in another run) update after the event. Controllers unsubscribe in `dispose()`.
- *Where do you violate SOLID?* Be honest: `update/delete` throwing `UnsupportedOperationException` on append-only DAOs (LSP), and services reading `SessionManager.getInstance()` (DIP). Both are listed in the architecture doc.

**Technology**
- *Why both JDBC and Hibernate?* JDBC where we need control: manual transactions, atomic `UPDATE ... WHERE quantity + ? >= 0`, batch inserts, reports with joins. Hibernate for simple entity CRUD with relationships (product→category, vendor↔product). The proposal says exactly this.
- *Why can't one transaction cover both?* Different connections. Nothing in the main workflows needs both atomically.
- *Why a `Launcher` class?* JavaFX refuses to start from a main class that extends `Application` unless the JavaFX modules are on the module path. The plain launcher avoids that, so the app runs from Maven, an IDE or a jar.
- *Why BCrypt?* Slow and salted on purpose. Same password hashes differently each time (tested in `passwordHasherSaltsAndVerifies`).
- *Why `BigDecimal` in `PricingCalculator`?* `0.1 + 0.2` is not `0.3` with doubles; money needs exact decimal rounding.

**Database and offline**
- *Why `ON DUPLICATE KEY UPDATE` and `quantity + ? >= 0`?* Atomic stock changes without read-modify-write races.
- *What happens when MySQL is down?* The app starts, login shows "database is not reachable". An already signed-in operator can keep adding products; they go to `data/offline_products.ser` and are uploaded later without duplicates.
- *What does not work offline?* Login, sales, reports. Say it before they ask (it is also in the README).
- *How does serialization stay safe?* `ObjectInputFilter` allow-list in `SnapshotServiceImpl`; there is a test that feeds it a `java.io.File` object.

**Testing**
- *How do you test services without a DB?* DAO interfaces + in-memory `FakeDb`, whose transaction manager really rolls back; `SaleServiceImplTest.insufficientStockRollsBackEverything`.
- *What is JaCoCo for?* Coverage report: `mvn test`, open `target/site/jacoco/index.html`. Put a screenshot of the business package on the slide.

## 4. Limits worth knowing before they are asked
- Login needs the database (no cached offline login).
- Offline sync covers new products only, not sales.
- `employee_count` is computed by counting users, not stored.
- Deleting a product or user that has sales/stock history is refused on purpose (audit trail).
- Product IDs are typed by the operator (needed so offline products can be created without asking the database for the next ID).
- Supply price per vendor-product exists in the table but the screens do not use it; Hibernate-mode vendor updates reset it to empty.
