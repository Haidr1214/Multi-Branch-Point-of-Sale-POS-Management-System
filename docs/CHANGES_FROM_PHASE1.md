# What changed compared with the Phase 1 class diagrams

The implementation follows the Phase 1 diagrams. These are the places where it differs, and why. If a slide or diagram still shows the old version, this is the list to update.

| Phase 1 | Implementation | Reason |
|---|---|---|
| `BranchService.incrementEmployeeCount`, `BranchController.increaseEmployeeCount` | removed | The ERD says employee count is derived, not stored. `BranchService` now fills `Branch.employeeCount` by counting the branch's users, so it can never drift. |
| `UserService.createUser(User u)` | `createUser(Role, username, name, email, rawPassword, branchCode, salary)` returns the `User` | Hashing and `UserFactory` live inside the service; controllers never see a hash or a concrete `User` subclass. Branch Managers' requests are forced to their own branch here. |
| `ProductService.addProduct(Product p)` | `addProduct(Product p, int initialQuantity)` | A new product needs opening stock in the operator's branch. |
| `SyncService.saveOffline(Product p)`, `OfflineStore.append(Product)` | `PendingProduct` (product + branch + opening quantity) | Without branch and quantity a synced product would arrive with no stock. |
| `InventoryDAO.updateQuantity(code, productId, qty)` | `adjustQuantity(code, productId, delta, defaultThreshold)` returning `boolean`, plus `getQuantity` | Setting an absolute quantity is a read-modify-write race. A relative, guarded `UPDATE` is atomic. |
| `BaseDAO` | gets `executeQuery(sql, RowMapper, params)` (no raw `ResultSet` returned), `executeUpdate`, `executeBatchUpdate`, `executeTransaction`, `executeInSession` | Returning an open `ResultSet` from a method would leak the connection. |
| Hibernate DAOs for branch, product, vendor | plus `HibernateCategoryDAO` and JDBC twins `JdbcBranchDAO`, `JdbcCategoryDAO`, `JdbcProductDAO`, `JdbcVendorDAO` | Categories are an entity too. The twins let the app fall back to JDBC if Hibernate cannot start, and let the whole system be tested without Hibernate. `DAOFactory.initialize()` decides. |
| `ViewFactory.createView(Role)` | additionally `createView(ViewId)` returning view + controller, `dashboardFor(Role)` | The navigator needs the controller to call `dispose()`. |
| `SplashController` plays an animation and calls `ConnectivityService` | calls `ServiceFactory.bootstrap()` (creates schema on first run, picks Hibernate or JDBC, reports online/offline) | First-run setup has to happen before anything else. |
| Handler names (`openBranches()`, `addCashier()`, ...) | `onBranches()`, `onAdd()`, ... | Naming convention only: FXML handlers are `onXxx`. `StaffController.onAdd` handles both Cashier and Operator through the role combo box. |
| – | added `BranchService.activateBranch`, `UserService.listAll`, `VendorService.unlinkProduct`, `ProductService.addCategory/getProduct/listProducts`, `InventoryService.getInventory`, `HeaderBar` UI component | Needed by the screens. |
