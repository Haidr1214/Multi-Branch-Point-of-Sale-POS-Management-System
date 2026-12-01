package com.pos.business.service.impl;

import com.pos.business.exception.AuthorizationException;
import com.pos.business.exception.ValidationException;
import com.pos.business.factory.UserFactory;
import com.pos.business.security.PasswordHasher;
import com.pos.business.security.PermissionService;
import com.pos.business.service.UserService;
import com.pos.data.dao.BranchDAO;
import com.pos.data.dao.DataAccessException;
import com.pos.data.dao.UserDAO;
import com.pos.model.Branch;
import com.pos.model.Permission;
import com.pos.model.Role;
import com.pos.model.User;
import java.util.List;

/** Default {@link UserService}. Branch Managers may only manage Cashiers and Data Entry Operators of their branch. */
public class UserServiceImpl extends AbstractService implements UserService {
    private static final int MIN_PASSWORD = 6;

    private final UserDAO userDAO;
    private final BranchDAO branchDAO;
    private final PasswordHasher hasher;

    public UserServiceImpl(UserDAO userDAO, BranchDAO branchDAO, PasswordHasher hasher, PermissionService permissions) {
        super(permissions);
        this.userDAO = userDAO;
        this.branchDAO = branchDAO;
        this.hasher = hasher;
    }

    private static boolean isStaffRole(Role r) {
        return r == Role.CASHIER || r == Role.DATA_ENTRY_OPERATOR;
    }

    /** Throws unless the current user may manage the given target user. */
    private void requireCanManage(User actor, User target) {
        if (actor.getRole() == Role.SUPER_ADMIN) {
            if (target.getRole() == Role.SUPER_ADMIN) throw new AuthorizationException("The administrator account cannot be changed here");
            return;
        }
        if (!isStaffRole(target.getRole()) || !actor.getBranchCode().equals(target.getBranchCode())) {
            throw new AuthorizationException("You can only manage staff of your own branch");
        }
    }

    private void checkPassword(String raw) {
        if (raw == null || raw.length() < MIN_PASSWORD) {
            throw new ValidationException("Password must be at least " + MIN_PASSWORD + " characters");
        }
    }

    @Override
    public User createUser(Role role, String username, String name, String email, String rawPassword,
                           String branchCode, double salary) {
        User actor = require(Permission.MANAGE_STAFF);
        if (role == null || role == Role.SUPER_ADMIN) throw new ValidationException("Choose a staff role");
        String branch = branchCode;
        if (actor.getRole() == Role.BRANCH_MANAGER) {
            if (!isStaffRole(role)) throw new AuthorizationException("Branch Managers can only create Cashiers and Data Entry Operators");
            branch = actor.getBranchCode();
        }
        String uname = requireText(username, "Username");
        if (!uname.matches("[A-Za-z0-9_.-]{3,30}")) {
            throw new ValidationException("Username must be 3-30 letters, digits, '.', '-' or '_'");
        }
        checkPassword(rawPassword);
        requireNonNegative(salary, "Salary");
        final String branchFinal = requireText(branch, "Branch");
        User user = UserFactory.create(role, uname, name == null ? null : name.trim(),
                email == null ? null : email.trim(), hasher.hash(rawPassword), branchFinal, salary);
        try {
            user.validate();
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
        guardRun(() -> {
            if (userDAO.exists(uname)) throw new ValidationException("Username '" + uname + "' is already taken");
            Branch b = branchDAO.findById(branchFinal);
            if (b == null) throw new ValidationException("Branch " + branchFinal + " does not exist");
            if (!b.isOperational()) throw new ValidationException("Branch " + branchFinal + " is deactivated");
            if (role == Role.BRANCH_MANAGER && userDAO.findByBranchAndRole(branchFinal, Role.BRANCH_MANAGER) != null) {
                throw new ValidationException("Branch " + branchFinal + " already has a Branch Manager");
            }
            userDAO.save(user);
        });
        return user;
    }

    @Override
    public void updateUser(User u) {
        User actor = require(Permission.MANAGE_STAFF);
        guardRun(() -> {
            User existing = userDAO.findByUsername(u.getUsername());
            if (existing == null) throw new ValidationException("User " + u.getUsername() + " does not exist");
            requireCanManage(actor, existing);
            existing.setName(requireText(u.getName(), "Name"));
            existing.setEmail(requireText(u.getEmail(), "Email"));
            requireNonNegative(u.getSalary(), "Salary");
            existing.setSalary(u.getSalary());
            try {
                existing.validate();
            } catch (IllegalArgumentException e) {
                throw new ValidationException(e.getMessage());
            }
            userDAO.update(existing);
        });
    }

    @Override
    public void changePassword(String username, String newPassword) {
        User actor = require(Permission.MANAGE_STAFF);
        checkPassword(newPassword);
        String hash = hasher.hash(newPassword);
        guardRun(() -> {
            User existing = userDAO.findByUsername(username);
            if (existing == null) throw new ValidationException("User " + username + " does not exist");
            requireCanManage(actor, existing);
            existing.setPasswordHash(hash);
            userDAO.update(existing);
        });
    }

    @Override
    public void deleteUser(String username) {
        User actor = require(Permission.MANAGE_STAFF);
        if (actor.getUsername().equals(username)) throw new ValidationException("You cannot delete your own account");
        guardRun(() -> {
            User existing = userDAO.findByUsername(username);
            if (existing == null) return;
            requireCanManage(actor, existing);
            try {
                userDAO.delete(username);
            } catch (DataAccessException e) {
                if (e.isConnectivityFailure()) throw e;
                throw new ValidationException("This user has sales or stock history and cannot be deleted");
            }
        });
    }

    @Override
    public List<User> listByBranch(String branchCode, Role role) {
        require(Permission.MANAGE_STAFF);
        requireBranchAccess(branchCode);
        return guard(() -> {
            List<User> all = userDAO.findByBranch(branchCode);
            if (role != null) all.removeIf(u -> u.getRole() != role);
            return all;
        });
    }

    @Override
    public List<User> listAll() {
        User actor = require(Permission.MANAGE_STAFF);
        if (actor.getRole() != Role.SUPER_ADMIN) throw new AuthorizationException("Only the Super Admin can list all users");
        return guard(userDAO::findAll);
    }
}
