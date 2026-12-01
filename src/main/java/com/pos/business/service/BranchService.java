package com.pos.business.service;

import com.pos.model.Branch;
import java.util.List;

/** Branch administration (Super Admin). Returned branches carry the derived employee count. */
public interface BranchService {
    void createBranch(Branch b);
    void updateBranch(Branch b);
    void deactivateBranch(String code);
    void activateBranch(String code);
    Branch getBranch(String code);
    List<Branch> listBranches();

    /** Moves an existing Branch Manager to a branch that has no manager yet. */
    void assignManager(String code, String username);
}
