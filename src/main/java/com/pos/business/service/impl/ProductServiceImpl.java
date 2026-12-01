package com.pos.business.service.impl;

import com.pos.business.exception.ValidationException;
import com.pos.business.security.PermissionService;
import com.pos.business.service.InventoryService;
import com.pos.business.service.ProductService;
import com.pos.data.dao.CategoryDAO;
import com.pos.data.dao.DataAccessException;
import com.pos.data.dao.ProductDAO;
import com.pos.model.Category;
import com.pos.model.MovementType;
import com.pos.model.Permission;
import com.pos.model.Product;
import com.pos.model.User;
import java.util.List;

/** Default {@link ProductService}. */
public class ProductServiceImpl extends AbstractService implements ProductService {
    private final ProductDAO productDAO;
    private final CategoryDAO categoryDAO;
    private final InventoryService inventory;

    public ProductServiceImpl(ProductDAO productDAO, CategoryDAO categoryDAO, InventoryService inventory,
                              PermissionService permissions) {
        super(permissions);
        this.productDAO = productDAO;
        this.categoryDAO = categoryDAO;
        this.inventory = inventory;
    }

    private void validate(Product p) {
        String id = requireText(p.getProductId(), "Product ID");
        if (!id.matches("[A-Za-z0-9_-]{1,30}")) throw new ValidationException("Product ID may contain letters, digits, '-' and '_'");
        p.setProductId(id);
        p.setName(requireText(p.getName(), "Product name"));
        if (p.getCategory() == null) throw new ValidationException("Category is required");
        requireNonNegative(p.getOriginalPrice(), "Original price");
        requireNonNegative(p.getSalePrice(), "Sale price");
        requireNonNegative(p.getPriceByUnit(), "Price by unit");
        requireNonNegative(p.getPriceByCarton(), "Price by carton");
    }

    @Override
    public void addProduct(Product p, int initialQuantity) {
        User user = require(Permission.MANAGE_PRODUCTS);
        validate(p);
        if (initialQuantity < 0) throw new ValidationException("Quantity cannot be negative");
        guardRun(() -> {
            if (productDAO.findById(p.getProductId()) != null) {
                throw new ValidationException("Product ID " + p.getProductId() + " already exists");
            }
            productDAO.save(p);
        });
        if (initialQuantity > 0) {
            inventory.adjustStock(user.getBranchCode(), p.getProductId(), initialQuantity, MovementType.RESTOCK);
        }
    }

    @Override
    public void updateProduct(Product p) {
        require(Permission.MANAGE_PRODUCTS);
        validate(p);
        guardRun(() -> {
            if (productDAO.findById(p.getProductId()) == null) {
                throw new ValidationException("Product " + p.getProductId() + " does not exist");
            }
            productDAO.update(p);
        });
    }

    @Override
    public void deleteProduct(String id) {
        require(Permission.MANAGE_PRODUCTS);
        guardRun(() -> {
            try {
                productDAO.delete(id);
            } catch (DataAccessException e) {
                if (e.isConnectivityFailure()) throw e;
                throw new ValidationException("This product has sales history and cannot be deleted");
            }
        });
    }

    @Override
    public Product getProduct(String id) {
        currentUser();
        return guard(() -> productDAO.findById(id));
    }

    @Override
    public List<Product> listProducts() {
        currentUser();
        return guard(productDAO::findAll);
    }

    @Override
    public List<Product> search(String term) {
        currentUser();
        if (term == null || term.isBlank()) return listProducts();
        return guard(() -> productDAO.search(term.trim()));
    }

    @Override
    public List<Product> getByCategory(Category cat) {
        currentUser();
        return guard(() -> productDAO.findByCategory(cat.getCategoryId()));
    }

    @Override
    public List<Category> listCategories() {
        currentUser();
        return guard(categoryDAO::findAll);
    }

    @Override
    public Category addCategory(String name) {
        require(Permission.MANAGE_PRODUCTS);
        String n = requireText(name, "Category name");
        return guard(() -> {
            Category existing = categoryDAO.findByName(n);
            if (existing != null) throw new ValidationException("Category '" + existing.getName() + "' already exists");
            Category c = new Category(n);
            categoryDAO.save(c);
            return c;
        });
    }
}
