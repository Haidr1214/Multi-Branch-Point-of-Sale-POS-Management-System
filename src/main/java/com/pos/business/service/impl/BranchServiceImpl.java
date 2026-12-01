package com.pos.business.service.impl;

import com.pos.business.exception.ValidationException;
import com.pos.business.security.PermissionService;
import com.pos.business.service.BranchService;
import com.pos.data.dao.BranchDAO;
import com.pos.data.dao.UserDAO;
import com.pos.model.Branch;
import com.pos.model.Permission;
import com.pos.model.Role;
import com.pos.model.User;
import java.util.List;

/** Default {@link BranchService}. */
public class BranchServiceImpl extends AbstractService implements BranchService {
    private final BranchDAO branchDAO;
    private final UserDAO userDAO;

    public BranchServiceImpl(BranchDAO branchDAO, UserDAO userDAO, PermissionService permissions) {
        super(permissions);
        this.branchDAO = branchDAO;
        this.userDAO = userDAO;
    }

    private void validate(Branch b) {
        String code = requireText(b.getBranchCode(), "Branch code");
        if (!code.matches("[A-Za-z0-9_-]{2,20}")) {
            throw new ValidationException("Branch code must be 2-20 letters, digits, '-' or '_'");
        }
        b.setBranchCode(code.toUpperCase());
        b.setName(requireText(b.getName(), "Branch name"));
        b.setCity(requireText(b.getCity(), "City"));
        if (b.getPhone() != null && !b.getPhone().isBlank() && !b.getPhone().matches("[0-9+()\\-\\s]{5,20}")) {
            throw new ValidationException("Phone number looks invalid");
        }
    }

    @Override
    public void createBranch(Branch b) {
        require(Permission.MANAGE_BRANCHES);
        validate(b);
        guardRun(() -> {
            if (branchDAO.findById(b.getBranchCode()) != null) {
                throw new ValidationException("Branch code " + b.getBranchCode() + " already exists");
            }
            branchDAO.save(b);
        });
    }

    @Override
    public void updateBranch(Branch b) {
        require(Permission.MANAGE_BRANCHES);
        validate(b);
        guardRun(() -> {
            if (branchDAO.findById(b.getBranchCode()) == null) {
                throw new ValidationException("Branch " + b.getBranchCode() + " does not exist");
            }
            branchDAO.update(b);
        });
    }

    private void setActive(String code, boolean active) {
        require(Permission.MANAGE_BRANCHES);
        guardRun(() -> {
            Branch b = branchDAO.findById(code);
            if (b == null) throw new ValidationException("Branch " + code + " does not exist");
            b.setActive(active);
            branchDAO.update(b);
        });
    }

    @Override
    public void deactivateBranch(String code) { setActive(code, false); }

    @Override
    public void activateBranch(String code) { setActive(code, true); }

    @Override
    public Branch getBranch(String code) {
        currentUser();
        return guard(() -> {
            Branch b = branchDAO.findById(code);
            if (b != null) b.setEmployeeCount(userDAO.countByBranch(code));
            return b;
        });
    }

    @Override
    public List<Branch> listBranches() {
        currentUser();
        return guard(() -> {
            List<Branch> all = branchDAO.findAll();
            for (Branch b : all) b.setEmployeeCount(userDAO.countByBranch(b.getBranchCode()));
            return all;
        });
    }

    @Override
    public void assignManager(String code, String username) {
        require(Permission.MANAGE_BRANCHES);
        guardRun(() -> {
            Branch b = branchDAO.findById(code);
            if (b == null) throw new ValidationException("Branch " + code + " does not exist");
            User manager = userDAO.findByUsername(username);
            if (manager == null || manager.getRole() != Role.BRANCH_MANAGER) {
                throw new ValidationException("Select an existing Branch Manager");
            }
            User current = userDAO.findByBranchAndRole(code, Role.BRANCH_MANAGER);
            if (current != null && !current.getUsername().equals(username)) {
                throw new ValidationException("Branch " + code + " already has a manager (" + current.getUsername() + ")");
            }
            manager.setBranchCode(code);
            userDAO.update(manager);
        });
    }
}
