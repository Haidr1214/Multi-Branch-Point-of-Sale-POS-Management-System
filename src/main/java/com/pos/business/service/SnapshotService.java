package com.pos.business.service;

import com.pos.model.AppSettings;
import com.pos.model.Report;
import java.io.File;

/** Saves and restores reports and settings as serialized Java objects. */
public interface SnapshotService {
    void saveReport(Report r, File f);
    Report loadReport(File f);
    void saveSettings(AppSettings s, File f);
    AppSettings loadSettings(File f);
}
