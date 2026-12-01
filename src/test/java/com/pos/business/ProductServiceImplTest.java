package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.exception.*;
import com.pos.business.service.impl.*;
import com.pos.model.*;
import com.pos.testsupport.BaseServiceTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductServiceImplTest extends BaseServiceTest {
    private ProductServiceImpl products;

    @BeforeEach
    void setUp() {
        InventoryServiceImpl inv = new InventoryServiceImpl(db.inventoryDAO, db.movementDAO, db.tx, events, permissions);
        products = new ProductServiceImpl(db.productDAO, db.categoryDAO, inv, permissions);
        loginAs(operator1);
    }

    private Product newProduct(String id) {
        return new Product(id, "Juice", db.categories.values().iterator().next(), 1.0, 2.0, 2.0, 20.0);
    }

    @Test
    void addProductStoresItAndOpensStockInOperatorsBranch() {
        products.addProduct(newProduct("P9"), 12);
        assertNotNull(db.products.get("P9"));
        assertEquals(12, db.qty("B1", "P9"));
        assertEquals(0, db.qty("B2", "P9"));
    }

    @Test
    void duplicateIdIsRejected() {
        assertThrows(ValidationException.class, () -> products.addProduct(newProduct("P1"), 0));
    }

    @Test
    void invalidProductsAreRejected() {
        Product p = newProduct("P9");
        p.setSalePrice(-1);
        assertThrows(ValidationException.class, () -> products.addProduct(p, 0));
        Product noName = newProduct("P8");
        noName.setName(" ");
        assertThrows(ValidationException.class, () -> products.addProduct(noName, 0));
        Product noCat = newProduct("P7");
        noCat.setCategory(null);
        assertThrows(ValidationException.class, () -> products.addProduct(noCat, 0));
        assertThrows(ValidationException.class, () -> products.addProduct(newProduct("P6"), -3));
        assertThrows(ValidationException.class, () -> products.addProduct(newProduct("bad id!"), 0));
    }

    @Test
    void updateRequiresExistingProduct() {
        Product p = newProduct("P1");
        p.setName("Renamed");
        products.updateProduct(p);
        assertEquals("Renamed", db.products.get("P1").getName());
        assertThrows(ValidationException.class, () -> products.updateProduct(newProduct("NOPE")));
    }

    @Test
    void searchMatchesNameAndIdAndBlankReturnsAll() {
        assertEquals(1, products.search("milk").size());
        assertEquals(1, products.search("p2").size());
        assertEquals(2, products.search("  ").size());
    }

    @Test
    void categoriesAreUniqueIgnoringCase() {
        Category c = products.addCategory("Snacks");
        assertTrue(c.getCategoryId() > 0);
        assertThrows(ValidationException.class, () -> products.addCategory("snacks"));
        assertThrows(ValidationException.class, () -> products.addCategory(" "));
    }

    @Test
    void onlyDataEntryOperatorMayChangeCatalogue() {
        loginAs(cashier1);
        assertThrows(AuthorizationException.class, () -> products.addProduct(newProduct("P9"), 0));
        assertThrows(AuthorizationException.class, () -> products.deleteProduct("P1"));
        assertEquals(2, products.listProducts().size(), "everybody may read the catalogue");
        loginAs(manager1);
        assertThrows(AuthorizationException.class, () -> products.updateProduct(newProduct("P1")));
    }

    @Test
    void offlineDatabaseIsReportedAsUnavailable() {
        db.offline = true;
        assertThrows(DatabaseUnavailableException.class, () -> products.addProduct(newProduct("P9"), 0));
    }
}
