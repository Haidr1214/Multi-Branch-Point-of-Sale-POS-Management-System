package com.pos.business.service;

import com.pos.model.Report;
import com.pos.model.ReportType;
import java.time.LocalDate;

/** Builds sales, inventory and performance reports. */
public interface ReportService {
    /**
     * Builds a sales report. For DAILY, WEEKLY and MONTHLY the range is derived from {@code to}
     * (the reference day); for CUSTOM both dates are used.
     *
     * @param branch branch code, or null for all branches (Super Admin only)
     */
    Report generateSalesReport(String branch, LocalDate from, LocalDate to, ReportType type);

    /** @param branch branch code, or null for all branches (Super Admin only) */
    Report generateInventoryReport(String branch);

    /** @return sales of all branches over the last 30 days (Super Admin only) */
    Report getBranchPerformance();

    /** @return all sales and all stock of the organization (Super Admin only) */
    Report getOrganizationReport();
}
