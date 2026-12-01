package com.pos.data.dao;

import com.pos.model.Sale;
import java.time.LocalDate;
import java.util.List;

/** Persistence operations for {@link Sale}s and their items. */
public interface SaleDAO extends GenericDAO<Sale, String> {
    List<Sale> findByBranch(String branchCode);

    /**
     * Finds sales whose date lies between the two days (inclusive).
     *
     * @param branchCode branch to filter by, or null for all branches
     */
    List<Sale> findBetween(String branchCode, LocalDate from, LocalDate to);
}
