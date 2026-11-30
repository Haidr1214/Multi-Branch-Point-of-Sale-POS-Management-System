package com.pos.business.service.impl;

import com.pos.business.exception.ValidationException;
import com.pos.business.security.PermissionService;
import com.pos.business.service.ReportService;
import com.pos.data.dao.InventoryDAO;
import com.pos.data.dao.SaleDAO;
import com.pos.model.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Default {@link ReportService}. Profit = sum(quantity x (unit price - original price)) - discount amounts. */
public class ReportServiceImpl extends AbstractService implements ReportService {
    private final SaleDAO saleDAO;
    private final InventoryDAO inventoryDAO;

    public ReportServiceImpl(SaleDAO saleDAO, InventoryDAO inventoryDAO, PermissionService permissions) {
        super(permissions);
        this.saleDAO = saleDAO;
        this.inventoryDAO = inventoryDAO;
    }

    private void checkScope(String branch) {
        if (branch == null) {
            require(Permission.VIEW_ALL_REPORTS);
        } else {
            requireAny(Permission.VIEW_BRANCH_REPORTS, Permission.VIEW_ALL_REPORTS);
            requireBranchAccess(branch);
        }
    }

    private static String newId(String p) {
        return p + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private static void summarize(Report r) {
        double revenue = 0, profit = 0;
        for (Sale s : r.getSales()) {
            revenue += s.getTotalAmount();
            double margin = 0;
            for (SaleItem i : s.getItems()) {
                margin += i.getQuantity() * (i.getUnitPrice() - i.getProduct().getOriginalPrice());
            }
            profit += margin - s.getDiscountAmount();
        }
        r.setTotalRevenue(Math.round(revenue * 100.0) / 100.0);
        r.setTotalProfit(Math.round(profit * 100.0) / 100.0);
    }

    /** Resolves the date range for DAILY / WEEKLY / MONTHLY relative to {@code reference}. */
    static LocalDate[] resolveRange(ReportType type, LocalDate from, LocalDate to) {
        LocalDate ref = to == null ? LocalDate.now() : to;
        switch (type) {
            case DAILY: return new LocalDate[] {ref, ref};
            case WEEKLY: return new LocalDate[] {ref.minusDays(6), ref};
            case MONTHLY: return new LocalDate[] {ref.withDayOfMonth(1), ref};
            case CUSTOM:
                if (from == null || to == null) throw new ValidationException("Choose both dates");
                if (to.isBefore(from)) throw new ValidationException("'To' date must not be before 'From' date");
                return new LocalDate[] {from, to};
            default: throw new ValidationException("Not a sales report type: " + type);
        }
    }

    @Override
    public Report generateSalesReport(String branch, LocalDate from, LocalDate to, ReportType type) {
        checkScope(branch);
        LocalDate[] range = resolveRange(type, from, to);
        Report r = new Report();
        r.setReportId(newId("R-"));
        r.setType(type);
        r.setBranchCode(branch);
        r.setFromDate(range[0]);
        r.setToDate(range[1]);
        r.setSales(guard(() -> saleDAO.findBetween(branch, range[0], range[1])));
        summarize(r);
        return r;
    }

    @Override
    public Report generateInventoryReport(String branch) {
        checkScope(branch);
        Report r = new Report();
        r.setReportId(newId("R-"));
        r.setType(ReportType.INVENTORY);
        r.setBranchCode(branch);
        r.setStockData(guard(() -> branch == null ? inventoryDAO.findAll() : inventoryDAO.findByBranch(branch)));
        return r;
    }

    @Override
    public Report getBranchPerformance() {
        require(Permission.VIEW_ALL_REPORTS);
        LocalDate today = LocalDate.now();
        Report r = new Report();
        r.setReportId(newId("R-"));
        r.setType(ReportType.BRANCH_PERFORMANCE);
        r.setFromDate(today.minusDays(29));
        r.setToDate(today);
        r.setSales(guard(() -> saleDAO.findBetween(null, r.getFromDate(), r.getToDate())));
        summarize(r);
        return r;
    }

    @Override
    public Report getOrganizationReport() {
        require(Permission.VIEW_ALL_REPORTS);
        Report r = new Report();
        r.setReportId(newId("R-"));
        r.setType(ReportType.CUSTOM);
        r.setSales(guard(saleDAO::findAll));
        r.setStockData(guard(inventoryDAO::findAll));
        summarize(r);
        return r;
    }
}
