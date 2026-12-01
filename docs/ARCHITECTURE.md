# Architecture

## 1. The three layers

| Layer | Package | Responsibility | May depend on |
|---|---|---|---|
| Presentation | `com.pos.presentation` | Show screens, read user input, call a service, show the result. No business rules, no SQL. | Business (service **interfaces**, events, exceptions), Model |
| Business | `com.pos.business` | Business rules (stock check, discount, tax, who may do what), validation, transactions, events. No UI, no SQL. | Data (DAO **interfaces**, `TransactionManager`), Model |
| Data | `com.pos.data` | Talk to MySQL (JDBC and Hibernate), manage connections and transactions, local offline file. | Model |
| Model | `com.pos.model` | Plain domain objects (`User`, `Product`, `Sale`, ...). Serializable. Four of them are Hibernate entities. | nothing |

The rules are checked automatically by `LayeringRulesTest`. For example it fails if a controller imports `java.sql`, `org.hibernate` or `com.pos.data`, or if the business layer imports `javafx`.

How a layer gets what it needs: a controller calls `ServiceFactory.getInstance().getSaleService()`. `ServiceFactory` is the one class that knows the concrete classes; it builds `SaleServiceImpl` with the DAOs it gets from `DAOFactory`.

## 2. Data flow of a real workflow: Cashier checkout

```
CashierController.onCheckout()                      presentation
   │  Ui.async(...)   -> runs on a background thread so the window never freezes
   ▼
SaleService.checkout(cart, discount, cashier)       business   (SaleServiceImpl)
   │  1. permission check          RoleBasedPermissionService: only CASHIER has PROCESS_SALE
   │  2. validate cart, merge duplicate lines, take the price from the product (not from the UI)
   │  3. PricingCalculator: subtotal -> discount -> tax -> total (BigDecimal, 2 decimals)
   │  4. TransactionManager.execute( ... )  ------------------------- BEGIN
   ▼
SaleDAO.save(sale)                                  data       (JdbcSaleDAO)
   │     INSERT sale + batch INSERT sale_item   (same connection, bound to the thread)
InventoryService.deductStockForSale(sale)           business
   ▼
InventoryDAO.adjustQuantity(branch, product, -qty)  data       (JdbcInventoryDAO)
   │     UPDATE branch_inventory SET quantity = quantity + ? WHERE ... AND quantity + ? >= 0
   │     0 rows changed -> InsufficientStockException -> ROLLBACK, nothing is saved
StockMovementDAO.save(movement)                     data       audit row of type SALE
   │  ------------------------------------------------------------- COMMIT
   ▼
EventPublisher.publish(StockUpdatedEvent / LowStockEvent)          Observer pattern
   ▼
CashierController.onChange(...) -> Platform.runLater -> product grid reloads with new stock
   ▼
ReceiptService.generateReceipt(sale) -> receipt dialog
```

Why the stock `UPDATE` carries its own `quantity + ? >= 0` condition: two cashiers can sell the last item at the same moment. The database decides atomically who gets it, so stock can never go negative, even if the check in Java was stale.

## 3. Design patterns

| Pattern | Classes | Why |
|---|---|---|
| **DAO** | `GenericDAO<T,ID>` and `UserDAO`, `ProductDAO`, ... with `Jdbc*` and `Hibernate*` implementations | SQL and Hibernate stay out of the business logic. Services are unit-tested with in-memory fake DAOs, no database needed. The JDBC and Hibernate versions of the same DAO are interchangeable. |
| **Singleton** | `DBConnection`, `SessionManager`, `AppConfig`, `HibernateUtil`, `SceneNavigator`, `ServiceFactory`, `DAOFactory` | Exactly one of each is meaningful: one set of DB credentials, one logged-in user, one set of settings, one window. |
| **Factory** | `UserFactory.create(role, ...)`, `DAOFactory`, `ServiceFactory`, `ViewFactory` | Callers ask for "a Cashier", "a SaleDAO", "the dashboard for this role" without knowing the concrete class. Adding a role or swapping Hibernate for JDBC touches one place. |
| **Observer** | `EventPublisher` (subject), `DataChangeListener` (observer), events `StockUpdatedEvent`, `LowStockEvent`, `SyncStatusChangedEvent` | The sale service does not know the cashier screen exists. Any screen can subscribe to stock changes. Controllers unsubscribe in `dispose()` when their screen closes. |

## 4. SOLID in this code

- **S**ingle responsibility: pricing is its own class (`PricingCalculator`), receipts are their own (`ReceiptService`), permissions are their own (`PermissionService`), one service per aggregate. `SaleServiceImpl` orchestrates, it does not do arithmetic or formatting.
- **O**pen/closed: a new role means one enum value, one entry in the permission map, one `UserFactory` case. A new report type is a new enum value and a branch in `ReportServiceImpl`. Switching persistence between Hibernate and JDBC is one flag in `DAOFactory`.
- **L**iskov substitution: `Cashier`, `BranchManager`, `DataEntryOperator`, `SuperAdmin` are used everywhere through `User`. Every DAO implementation can replace its interface. *Known weak spot:* `JdbcSaleDAO.update` and the stock-movement `update/delete` throw `UnsupportedOperationException` because sales and the audit log are append-only. That is a deliberate business rule, but it is a small LSP compromise inherited from the shared `GenericDAO` interface.
- **I**nterface segregation: small focused interfaces (`ReceiptService`, `ConnectivityService`, `SnapshotService`, `DataChangeListener` with one method). Controllers only see the services they use.
- **D**ependency inversion: services depend on DAO interfaces and on `PermissionService` / `PricingCalculator` abstractions, receive them through the constructor, and never call `new JdbcSomething()`. Only the composition root (`ServiceFactory`) does. *Known weak spot:* services read the current user from the `SessionManager` singleton, which is a hidden dependency. Tests handle it by setting the session, but passing the user in would be cleaner.

## 5. Transactions

- JDBC: `TransactionManager.execute(work)` opens one connection, turns auto-commit off, binds the connection to the current thread, runs the work, commits, or rolls back on any exception. Every `BaseDAO` call made inside the work joins that connection automatically.
- Used for: checkout (sale + items + stock + audit), stock adjustment (stock + audit), vendor save with its product links (JDBC mode).
- Hibernate DAOs open a session and a transaction per call (`BaseDAO.executeInSession`).
- Because the two APIs use different connections, a sale (JDBC) and a product (Hibernate) cannot share one transaction. The design keeps them apart: nothing in one use case needs both atomically except offline sync, which compensates manually (see `SyncServiceImpl.upload`).

## 6. Offline behaviour

1. The operator saves a product. `ProductService.addProduct` throws `DatabaseUnavailableException` because the data layer saw a connection error (`DataAccessException.isConnectivityFailure()`).
2. `ProductController` catches exactly that exception and calls `SyncService.saveOffline(PendingProduct)`. The product, branch and opening stock go into `data/offline_products.ser` (Java serialization). The file survives a restart.
3. `SyncStatusChangedEvent` is published, the orange banner appears with the number of waiting records.
4. When the database is back, "Upload offline data" calls `SyncService.syncPending()`. For each record: skip if the product ID already exists, otherwise insert product, opening stock and an audit row. Whatever fails stays in the queue.

## 7. Security

- Passwords: BCrypt (cost 10) via `PasswordHasher`; the plain password never reaches a DAO.
- Roles are enforced in the business layer (`require(Permission.X)` at the start of each service method), not only by hiding buttons.
- Branch scoping: Branch Managers, Operators and Cashiers can only read and change their own branch (`requireBranchAccess`).
- All SQL uses `PreparedStatement` parameters.
- DB credentials come from `config/database.properties` (git-ignored) or environment variables, never from source code.
- Snapshot loading uses an `ObjectInputFilter` allow-list (`com.pos.model.*`, JDK collections and time classes), so a tampered `.ser` file cannot instantiate arbitrary classes.
