package com.pos.business.service.impl;

import com.pos.business.exception.ServiceException;
import com.pos.business.exception.ValidationException;
import com.pos.business.security.PermissionService;
import com.pos.business.service.SnapshotService;
import com.pos.model.AppSettings;
import com.pos.model.Permission;
import com.pos.model.Report;
import java.io.File;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.StreamCorruptedException;
import java.nio.file.Files;

/**
 * Saves {@link Report}s and {@link AppSettings} as serialized Java objects. When loading, only
 * classes from {@code com.pos.model} and the JDK collections / time classes are accepted.
 */
public class SnapshotServiceImpl extends AbstractService implements SnapshotService {
    private static final ObjectInputFilter FILTER = ObjectInputFilter.Config.createFilter(
            "com.pos.model.*;java.util.*;java.time.*;java.lang.*;!*");

    public SnapshotServiceImpl(PermissionService permissions) {
        super(permissions);
    }

    private void write(Object o, File f) {
        if (f == null) throw new ValidationException("Choose a file");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(f.toPath()))) {
            out.writeObject(o);
        } catch (IOException e) {
            throw new ServiceException("Could not save snapshot: " + e.getMessage(), e);
        }
    }

    private <T> T read(File f, Class<T> type) {
        if (f == null || !f.isFile()) throw new ValidationException("Snapshot file not found");
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(f.toPath()))) {
            in.setObjectInputFilter(FILTER);
            Object o = in.readObject();
            if (!type.isInstance(o)) throw new ValidationException("This file does not contain a " + type.getSimpleName());
            return type.cast(o);
        } catch (StreamCorruptedException | InvalidClassException | ClassNotFoundException e) {
            throw new ValidationException("This file is not a valid POS snapshot");
        } catch (IOException e) {
            throw new ServiceException("Could not read snapshot: " + e.getMessage(), e);
        }
    }

    @Override
    public void saveReport(Report r, File f) {
        requireAny(Permission.VIEW_BRANCH_REPORTS, Permission.VIEW_ALL_REPORTS);
        write(r, f);
    }

    @Override
    public Report loadReport(File f) {
        requireAny(Permission.VIEW_BRANCH_REPORTS, Permission.VIEW_ALL_REPORTS);
        return read(f, Report.class);
    }

    @Override
    public void saveSettings(AppSettings s, File f) {
        requireAny(Permission.VIEW_BRANCH_REPORTS, Permission.VIEW_ALL_REPORTS);
        write(s, f);
    }

    @Override
    public AppSettings loadSettings(File f) {
        requireAny(Permission.VIEW_BRANCH_REPORTS, Permission.VIEW_ALL_REPORTS);
        return read(f, AppSettings.class);
    }
}
