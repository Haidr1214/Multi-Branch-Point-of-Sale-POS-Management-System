package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.exception.*;
import com.pos.business.service.impl.ReportServiceImpl;
import com.pos.model.*;
import com.pos.testsupport.BaseServiceTest;
import java.time.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReportServiceImplTest extends BaseServiceTest {
    private ReportServiceImpl reports;
    private final LocalDate today = LocalDate.of(2026, 11, 20);

    @BeforeEach
    void setUp() {
        reports = new ReportServiceImpl(db.saleDAO, db.inventoryDAO, permissions);
        addSale("S1", "B1", today, 2);                // revenue 4.40 (2 x 2.00 + 10% tax), cost 2.00
        addSale("S2", "B1", today.minusDays(3), 1);
        addSale("S3", "B1", today.minusDays(10), 1);  // outside a week
        addSale("S4", "B2", today, 5);
    }

    private void addSale(String id, String branch, LocalDate day, int qty) {
        Sale s = new Sale();
        s.setSaleId(id);
        s.setBranchCode(branch);
        s.setCashier((Cashier) cashier1);
        s.setSaleDate(day.atTime(12, 0));
        s.getItems().add(new SaleItem(milk, qty, 2.0));
        double sub = qty * 2.0;
        s.setSubtotal(sub);
        s.setTaxAmount(sub * 0.1);
        s.setTotalAmount(sub * 1.1);
        db.sales.put(id, s);
    }

    @Test
    void dailyReportContainsOnlyThatDay() {
        loginAs(manager1);
        Report r = reports.generateSalesReport("B1", null, today, ReportType.DAILY);
        assertEquals(1, r.getSales().size());
        assertEquals(4.40, r.getTotalRevenue(), 0.001);
    }

    @Test
    void profitIsMarginBeforeTax() {
        loginAs(manager1);
        Report r = reports.generateSalesReport("B1", null, today, ReportType.DAILY);
        assertEquals(2.00, r.getTotalProfit(), 0.001); // 2 units x (2.00 - 1.00)
    }

    @Test
    void weeklyIsSevenDaysEndingAtReference() {
        loginAs(manager1);
        Report r = reports.generateSalesReport("B1", null, today, ReportType.WEEKLY);
        assertEquals(today.minusDays(6), r.getFromDate());
        assertEquals(2, r.getSales().size());
    }

    @Test
    void monthlyStartsAtFirstOfMonth() {
        loginAs(manager1);
        Report r = reports.generateSalesReport("B1", null, today, ReportType.MONTHLY);
        assertEquals(LocalDate.of(2026, 11, 1), r.getFromDate());
        assertEquals(3, r.getSales().size());
    }

    @Test
    void customRangeIsValidated() {
        loginAs(manager1);
        Report r = reports.generateSalesReport("B1", today.minusDays(11), today.minusDays(9), ReportType.CUSTOM);
        assertEquals(1, r.getSales().size());
        assertThrows(ValidationException.class, () -> reports.generateSalesReport("B1", today, today.minusDays(1), ReportType.CUSTOM));
        assertThrows(ValidationException.class, () -> reports.generateSalesReport("B1", null, today, ReportType.CUSTOM));
    }

    @Test
    void managerIsLimitedToOwnBranch() {
        loginAs(manager1);
        assertThrows(AuthorizationException.class, () -> reports.generateSalesReport("B2", null, today, ReportType.DAILY));
        assertThrows(AuthorizationException.class, () -> reports.generateSalesReport(null, null, today, ReportType.DAILY));
        assertThrows(AuthorizationException.class, () -> reports.getBranchPerformance());
        assertThrows(AuthorizationException.class, () -> reports.generateInventoryReport("B2"));
    }

    @Test
    void adminSeesAllBranchesAndPerformance() {
        loginAs(admin);
        Report all = reports.generateSalesReport(null, null, today, ReportType.DAILY);
        assertEquals(2, all.getSales().size());
        assertEquals(2, all.getRevenueByBranch().size());
        assertEquals(ReportType.BRANCH_PERFORMANCE, reports.getBranchPerformance().getType());
        assertEquals(3, reports.generateInventoryReport(null).getStockData().size());
    }

    @Test
    void cashierAndOperatorCannotReadReports() {
        loginAs(cashier1);
        assertThrows(AuthorizationException.class, () -> reports.generateSalesReport("B1", null, today, ReportType.DAILY));
        loginAs(operator1);
        assertThrows(AuthorizationException.class, () -> reports.generateInventoryReport("B1"));
    }

    @Test
    void inventoryReportIsBranchData() {
        loginAs(manager1);
        Report r = reports.generateInventoryReport("B1");
        assertEquals(2, r.getStockData().size());
        assertEquals(ReportType.INVENTORY, r.getType());
    }
}
