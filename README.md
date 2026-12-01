# Multi-Branch POS Management System

A desktop Point of Sale system for retail businesses that run several branches. One Super Admin controls the branches, each branch has a manager, a data entry operator and cashiers, and every role only sees what it needs. Sales, stock, vendors and reports live in one MySQL database.

Built with Java 17, JavaFX, JDBC and Hibernate on a **three-layer architecture** (Presentation → Business → Data).

## University Details
**Section:** SE-9A  
**Project:** Multi-Branch POS Management System (Phase 2: layered architecture)

## Contributors
| Name | Roll Number | GitHub |
|---|---|---|
| Rana Ahsan Ahmad | 22L-7895 | _add link_ |
| Ammar Haider | 22L-7985 | _add link_ |
| Haider Khan | 22L-3000 | _add link_ |

## Demo
Demo video (2 min): _add link here_

## Screenshots
| | |
|---|---|
| ![Role selection](docs/screenshots/01_role_selection.png) **Role selection** | ![Cashier](docs/screenshots/18_cashier_cart.png) **Cashier: cart, discount, tax, checkout** |
| ![Branches](docs/screenshots/04_branches.png) **Branch management (Super Admin)** | ![Products](docs/screenshots/14_products.png) **Products and categories (Data Entry Operator)** |
| ![Stock](docs/screenshots/15_branch_stock.png) **Branch stock with low-stock highlighting** | ![Vendors](docs/screenshots/17_vendors.png) **Vendors and the products they supply** |
| ![Sales report](docs/screenshots/07_reports_sales.png) **Sales report** | ![Performance](docs/screenshots/09_reports_performance.png) **Branch performance (Super Admin)** |

## Features

**Super Admin**
- Create, edit, activate and deactivate branches (unique branch codes)
- Create Branch Managers and assign or move them between branches
- See and manage every user account
- Organization-wide sales, inventory and branch performance reports

**Branch Manager**
- Add, edit and remove Cashiers and Data Entry Operators of their own branch
- Manage vendors and the products each vendor supplies
- Branch sales report (daily, weekly, monthly, custom range), inventory report, low-stock alerts

**Data Entry Operator**
- Add, update and delete products; add categories
- Restock or adjust stock of their branch; every change is written to a stock log
- If the database goes down the operator can keep adding products. They are stored in a local file and uploaded later with one click, without creating duplicates

**Cashier**
- Search products, filter by category, build a cart, apply a discount
- Tax and totals are calculated automatically, the sale is saved, stock is deducted and a receipt is produced in one database transaction
- See the branch's previous sales and reprint receipts

**For everyone**
- BCrypt-hashed passwords, role-based permissions checked in the business layer
- Reports and settings can be saved as serialized snapshots and restored later

## Architecture
```
Presentation  JavaFX + FXML controllers   (com.pos.presentation)
     |   talks to service interfaces only
Business      services, rules, permissions, events   (com.pos.business)
     |   talks to DAO interfaces only
Data          JDBC + Hibernate DAOs, transactions, offline store   (com.pos.data)
     |
MySQL
```
`com.pos.model` holds the domain objects shared by all layers. A unit test (`LayeringRulesTest`) fails the build if a layer imports something it should not, for example JavaFX in the business layer or SQL in a controller.

![Package diagram](docs/diagrams/08_package.png)

More detail: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (layers, a full data-flow walk-through, design patterns, SOLID) and the diagrams in [docs/diagrams](docs/diagrams).

### Design patterns
| Pattern | Where |
|---|---|
| DAO | `data/dao`: one interface per entity, JDBC and Hibernate implementations |
| Singleton | `DBConnection`, `SessionManager`, `AppConfig`, `SceneNavigator`, `ServiceFactory`, `DAOFactory` |
| Factory | `UserFactory` (user by role), `DAOFactory`, `ServiceFactory`, `ViewFactory` |
| Observer | `EventPublisher` and `DataChangeListener`: cashier and product screens refresh on stock and sync events |

## Tech stack
| | Used for |
|---|---|
| Java 17 | language |
| JavaFX 17 + FXML | desktop UI, layout kept apart from logic |
| MySQL 8 | database |
| JDBC | parameterized queries and manual transactions (sales, stock, users) |
| Hibernate 6 | entity mapping for branches, categories, products, vendors |
| jBCrypt | password hashing |
| Maven | build and dependencies |
| JUnit 5 + JaCoCo | tests and coverage |
| JavaDoc | API docs |
| Java serialization | report and settings snapshots, offline queue |

## How to run

### 1. Requirements
- JDK 17 or newer (`java --version`)
- Maven 3.8+ (`mvn --version`)
- MySQL 8 running locally (default port 3306)

### 2. Configure the database login
```bash
cp config/database.properties.example config/database.properties
```
Open `config/database.properties` and set `db.user` and `db.password` to your MySQL account. You do not have to create the database: on first start the app creates `pos_db`, the tables and the demo data.

### 3. Start the app
```bash
mvn clean javafx:run
```

### Demo logins
| Role | Username | Password |
|---|---|---|
| Super Admin | `admin` | `admin123` |
| Branch Manager | `manager_lhr` (also `_khi`, `_isb`) | `manager123` |
| Data Entry Operator | `operator_lhr` (also `_khi`, `_isb`) | `operator123` |
| Cashier | `cashier_lhr` (also `_khi`, `_isb`) | `cashier123` |

Pick the matching role on the first screen, then sign in. Three branches (LHR01, KHI01, ISB01), 32 products and 30 days of sales are loaded as demo data. Set `db.seed.demo=false` before the first start if you want an empty system.

### Tests, coverage, docs
```bash
mvn test                  # 110 unit tests, no database needed
# coverage report: target/site/jacoco/index.html
mvn javadoc:javadoc       # target/site/apidocs/index.html
```

### Troubleshooting
- **"Database is offline" on the splash screen**: MySQL is not running or the login in `config/database.properties` is wrong. Fix it and press Retry.
- **`Hibernate could not start ... Falling back to JDBC` in the console**: the app still works, the entity DAOs just use the JDBC versions. Check the Hibernate error printed above that line.
- Start over with demo data: `DROP DATABASE pos_db;` in MySQL, then start the app again.

## Project structure
```
src/main/java/com/pos
├── Launcher.java            entry point (non-JavaFX class so it runs from the classpath)
├── model/                   User (+4 roles), Branch, Product, Vendor, Sale, Report, ...
├── presentation/
│   ├── MainApp.java
│   ├── controller/          one controller per screen
│   ├── navigation/          SceneNavigator, ViewFactory, ViewId
│   └── util/                HeaderBar, Ui helpers
├── business/
│   ├── service/             service interfaces
│   ├── service/impl/        implementations
│   ├── security/            permissions, session, password hashing, settings
│   ├── event/               Observer pattern
│   ├── factory/             UserFactory, ServiceFactory
│   └── exception/
└── data/
    ├── config/              DBConnection, TransactionManager, HibernateUtil, DatabaseInitializer
    ├── dao/                 DAO interfaces
    ├── dao/impl/            JDBC + Hibernate implementations, DAOFactory
    └── offline/             OfflineStore, ConnectivityChecker
src/main/resources/          FXML, CSS, images, db/V1__schema.sql, db/V2__demo_data.sql
src/test/java/               unit tests with in-memory fake DAOs
docs/                        architecture notes, diagrams, screenshots
```

## Known limits
- Login needs the database. Offline mode covers adding products to a session that was already signed in when the connection dropped.
- Offline sync is one-way (upload of new products). Sales are not recorded offline.
- Prices are stored as `double` in the model; calculations use `BigDecimal` and round to cents.
