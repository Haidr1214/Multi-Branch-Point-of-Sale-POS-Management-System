package com.pos.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A generated report (sales, inventory or branch performance). It is
 * {@link Serializable} so it can be saved as a snapshot; every object it
 * references is serializable too.
 */
public class Report implements Serializable {
    private static final long serialVersionUID = 1L;

    private String reportId;
    private ReportType type;
    private String branchCode;
    private LocalDate fromDate;
    private LocalDate toDate;
    private LocalDateTime generatedAt = LocalDateTime.now();
    private List<Sale> sales = new ArrayList<>();
    private List<BranchInventory> stockData = new ArrayList<>();
    private double totalRevenue;
    private double totalProfit;

    /** @return true if the report contains any sale or stock row */
    public boolean hasData() { return !sales.isEmpty() || !stockData.isEmpty(); }

    /** @return revenue grouped by branch code, in insertion order */
    public Map<String, Double> getRevenueByBranch() {
        Map<String, Double> m = new LinkedHashMap<>();
        for (Sale s : sales) m.merge(s.getBranchCode(), s.getTotalAmount(), Double::sum);
        return m;
    }

    /** @return revenue grouped by sale date (one entry per day), sorted by date */
    public Map<LocalDate, Double> getRevenueByDay() {
        Map<LocalDate, Double> m = new java.util.TreeMap<>();
        for (Sale s : sales) m.merge(s.getSaleDate().toLocalDate(), s.getTotalAmount(), Double::sum);
        return m;
    }

    public String getReportId() { return reportId; }
    public void setReportId(String reportId) { this.reportId = reportId; }
    public ReportType getType() { return type; }
    public void setType(ReportType type) { this.type = type; }
    public String getBranchCode() { return branchCode; }
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
    public LocalDate getFromDate() { return fromDate; }
    public void setFromDate(LocalDate fromDate) { this.fromDate = fromDate; }
    public LocalDate getToDate() { return toDate; }
    public void setToDate(LocalDate toDate) { this.toDate = toDate; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    public List<Sale> getSales() { return sales; }
    public void setSales(List<Sale> sales) { this.sales = sales; }
    public List<BranchInventory> getStockData() { return stockData; }
    public void setStockData(List<BranchInventory> stockData) { this.stockData = stockData; }
    public double getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(double totalRevenue) { this.totalRevenue = totalRevenue; }
    public double getTotalProfit() { return totalProfit; }
    public void setTotalProfit(double totalProfit) { this.totalProfit = totalProfit; }
}
