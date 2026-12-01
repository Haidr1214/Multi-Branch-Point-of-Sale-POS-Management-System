package com.pos.testsupport;

import com.pos.data.config.TransactionManager;
import com.pos.data.dao.*;
import com.pos.model.*;
import java.util.*;
import java.util.concurrent.Callable;

/** In-memory replacement of the database for unit tests, with DAOs and a transaction manager that really rolls back. */
public class FakeDb {
    public Map<String, User> users = new LinkedHashMap<>();
    public Map<String, Branch> branches = new LinkedHashMap<>();
    public Map<Integer, Category> categories = new LinkedHashMap<>();
    public Map<String, Product> products = new LinkedHashMap<>();
    public Map<String, int[]> stock = new LinkedHashMap<>();          // "branch|product" -> {qty, threshold}
    public Map<String, Sale> sales = new LinkedHashMap<>();
    public List<StockMovement> movements = new ArrayList<>();
    public Map<String, Vendor> vendors = new LinkedHashMap<>();
    public boolean offline = false;
    private int nextCategoryId = 1;

    public final UserDAO userDAO = new FakeUserDAO();
    public final BranchDAO branchDAO = new FakeBranchDAO();
    public final CategoryDAO categoryDAO = new FakeCategoryDAO();
    public final ProductDAO productDAO = new FakeProductDAO();
    public final InventoryDAO inventoryDAO = new FakeInventoryDAO();
    public final SaleDAO saleDAO = new FakeSaleDAO();
    public final StockMovementDAO movementDAO = new FakeMovementDAO();
    public final VendorDAO vendorDAO = new FakeVendorDAO();
    public final TransactionManager tx = new FakeTx();

    private void check() {
        if (offline) throw new DataAccessException("offline", new java.net.ConnectException("refused"));
    }

    // ---------- convenience builders ----------
    public Branch addBranch(String code) {
        Branch b = new Branch(code, "Branch " + code, "City", "Addr", "0300000000");
        branches.put(code, b);
        return b;
    }

    private static final Map<String, String> HASH_CACHE = new HashMap<>();

    public User addUser(Role role, String username, String password, String branch) {
        String hash = HASH_CACHE.computeIfAbsent(password, p -> new com.pos.business.security.PasswordHasher().hash(p));
        User u = com.pos.business.factory.UserFactory.create(role, username, username + " name", username + "@x.com",
                hash, branch, 1000);
        users.put(username, u);
        return u;
    }

    public Category addCategory(String name) {
        Category c = new Category(nextCategoryId++, name);
        categories.put(c.getCategoryId(), c);
        return c;
    }

    public Product addProduct(String id, String name, Category c, double cost, double price) {
        Product p = new Product(id, name, c, cost, price, price, price * 10);
        products.put(id, p);
        return p;
    }

    public void setStock(String branch, String productId, int qty, int threshold) {
        stock.put(branch + "|" + productId, new int[] {qty, threshold});
    }

    public int qty(String branch, String productId) {
        int[] s = stock.get(branch + "|" + productId);
        return s == null ? 0 : s[0];
    }

    // ---------- transaction manager with real rollback ----------
    private class FakeTx extends TransactionManager {
        private boolean active;

        @Override
        public boolean isActive() { return active; }

        @Override
        public <T> T execute(Callable<T> work) {
            if (active) return run(work);
            Map<String, int[]> stockCopy = new LinkedHashMap<>();
            stock.forEach((k, v) -> stockCopy.put(k, v.clone()));
            Map<String, Sale> salesCopy = new LinkedHashMap<>(sales);
            List<StockMovement> moveCopy = new ArrayList<>(movements);
            active = true;
            try {
                return run(work);
            } catch (RuntimeException e) {
                stock = stockCopy;
                sales = salesCopy;
                movements = moveCopy;
                throw e;
            } finally {
                active = false;
            }
        }

        private <T> T run(Callable<T> work) {
            try {
                return work.call();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new DataAccessException(e.getMessage(), e);
            }
        }
    }

    // ---------- DAOs ----------
    private class FakeUserDAO implements UserDAO {
        public void save(User u) { check(); users.put(u.getUsername(), u); }
        public User findById(String id) { return findByUsername(id); }
        public User findByUsername(String n) { check(); return users.get(n); }
        public List<User> findAll() { check(); return new ArrayList<>(users.values()); }
        public List<User> findByBranch(String code) { check(); return users.values().stream().filter(u -> code.equals(u.getBranchCode())).collect(java.util.stream.Collectors.toList()); }
        public int countByBranch(String code) { return findByBranch(code).size(); }
        public User findByBranchAndRole(String code, Role r) { return findByBranch(code).stream().filter(u -> u.getRole() == r).findFirst().orElse(null); }
        public boolean exists(String n) { check(); return users.containsKey(n); }
        public void update(User u) { check(); users.put(u.getUsername(), u); }
        public void delete(String id) { check(); users.remove(id); }
    }

    private class FakeBranchDAO implements BranchDAO {
        public void save(Branch b) { check(); branches.put(b.getBranchCode(), b); }
        public Branch findById(String c) { check(); return branches.get(c); }
        public List<Branch> findAll() { check(); return new ArrayList<>(branches.values()); }
        public void update(Branch b) { check(); branches.put(b.getBranchCode(), b); }
        public void delete(String c) { check(); branches.remove(c); }
    }

    private class FakeCategoryDAO implements CategoryDAO {
        public void save(Category c) { check(); c.setCategoryId(nextCategoryId++); categories.put(c.getCategoryId(), c); }
        public Category findById(Integer id) { check(); return categories.get(id); }
        public Category findByName(String n) { check(); return categories.values().stream().filter(c -> c.getName().equalsIgnoreCase(n)).findFirst().orElse(null); }
        public List<Category> findAll() { check(); return new ArrayList<>(categories.values()); }
        public void update(Category c) { check(); categories.put(c.getCategoryId(), c); }
        public void delete(Integer id) { check(); categories.remove(id); }
    }

    private class FakeProductDAO implements ProductDAO {
        public void save(Product p) { check(); products.put(p.getProductId(), p); }
        public Product findById(String id) { check(); return products.get(id); }
        public List<Product> findAll() { check(); return new ArrayList<>(products.values()); }
        public List<Product> search(String t) { check(); String l = t.toLowerCase(); return products.values().stream().filter(p -> p.getName().toLowerCase().contains(l) || p.getProductId().toLowerCase().contains(l)).collect(java.util.stream.Collectors.toList()); }
        public List<Product> findByCategory(int id) { check(); return products.values().stream().filter(p -> p.getCategory().getCategoryId() == id).collect(java.util.stream.Collectors.toList()); }
        public void update(Product p) { check(); products.put(p.getProductId(), p); }
        public void delete(String id) { check(); products.remove(id); }
    }

    private class FakeInventoryDAO implements InventoryDAO {
        private BranchInventory row(String key) {
            String[] k = key.split("\\|");
            int[] v = stock.get(key);
            return new BranchInventory(k[0], products.get(k[1]), v[0], v[1]);
        }
        public void save(BranchInventory bi) { check(); stock.put(bi.getBranchCode() + "|" + bi.getProduct().getProductId(), new int[] {bi.getQuantity(), bi.getLowStockThreshold()}); }
        public BranchInventory findById(Key k) { check(); String key = k.branchCode() + "|" + k.productId(); return stock.containsKey(key) ? row(key) : null; }
        public List<BranchInventory> findAll() { check(); List<BranchInventory> l = new ArrayList<>(); for (String k : stock.keySet()) l.add(row(k)); return l; }
        public List<BranchInventory> findByBranch(String b) { check(); List<BranchInventory> l = new ArrayList<>(); for (String k : stock.keySet()) if (k.startsWith(b + "|")) l.add(row(k)); return l; }
        public List<BranchInventory> findLowStock(String b) { List<BranchInventory> l = findByBranch(b); l.removeIf(i -> i.getQuantity() > i.getLowStockThreshold()); return l; }
        public int getQuantity(String b, String p) { check(); return qty(b, p); }
        public boolean adjustQuantity(String b, String p, int delta, int thr) {
            check();
            String key = b + "|" + p;
            int[] s = stock.get(key);
            if (s == null) {
                if (delta < 0) return false;
                stock.put(key, new int[] {delta, thr});
                return true;
            }
            if (s[0] + delta < 0) return false;
            s[0] += delta;
            return true;
        }
        public void update(BranchInventory bi) { save(bi); }
        public void delete(Key k) { stock.remove(k.branchCode() + "|" + k.productId()); }
    }

    private class FakeSaleDAO implements SaleDAO {
        public void save(Sale s) { check(); sales.put(s.getSaleId(), s); }
        public Sale findById(String id) { check(); return sales.get(id); }
        public List<Sale> findAll() { check(); return new ArrayList<>(sales.values()); }
        public List<Sale> findByBranch(String b) { check(); List<Sale> l = new ArrayList<>(); for (Sale s : sales.values()) if (b.equals(s.getBranchCode())) l.add(s); return l; }
        public List<Sale> findBetween(String b, java.time.LocalDate f, java.time.LocalDate t) {
            check();
            List<Sale> l = new ArrayList<>();
            for (Sale s : sales.values()) {
                java.time.LocalDate d = s.getSaleDate().toLocalDate();
                if ((b == null || b.equals(s.getBranchCode())) && !d.isBefore(f) && !d.isAfter(t)) l.add(s);
            }
            return l;
        }
        public void update(Sale s) { throw new UnsupportedOperationException(); }
        public void delete(String id) { sales.remove(id); }
    }

    private class FakeMovementDAO implements StockMovementDAO {
        public void save(StockMovement m) { check(); movements.add(m); }
        public StockMovement findById(String id) { return movements.stream().filter(m -> m.getMovementId().equals(id)).findFirst().orElse(null); }
        public List<StockMovement> findAll() { return new ArrayList<>(movements); }
        public List<StockMovement> findByBranch(String b) { List<StockMovement> l = new ArrayList<>(); for (StockMovement m : movements) if (b.equals(m.getBranchCode())) l.add(m); return l; }
        public void update(StockMovement m) { throw new UnsupportedOperationException(); }
        public void delete(String id) { throw new UnsupportedOperationException(); }
    }

    private class FakeVendorDAO implements VendorDAO {
        public void save(Vendor v) { check(); vendors.put(v.getVendorId(), v); }
        public Vendor findById(String id) { check(); return vendors.get(id); }
        public List<Vendor> findAll() { check(); return new ArrayList<>(vendors.values()); }
        public void update(Vendor v) { check(); vendors.put(v.getVendorId(), v); }
        public void delete(String id) { check(); vendors.remove(id); }
    }
}
