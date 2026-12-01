package com.pos.data.offline;

import com.pos.model.PendingProduct;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Local file queue (Java serialization) for records created while the database was
 * unreachable. The file survives application restarts (NFR-10).
 */
public class OfflineStore {
    private final Path file;

    /** Uses {@code data/offline_products.ser} in the working directory. */
    public OfflineStore() {
        this(Paths.get("data", "offline_products.ser"));
    }

    /** @param file location of the queue file (used by tests) */
    public OfflineStore(Path file) {
        this.file = file;
    }

    /** Adds one pending product to the queue. */
    public synchronized void append(PendingProduct p) {
        List<PendingProduct> all = readAll();
        all.add(p);
        writeAll(all);
    }

    /** @return all queued products (empty if none) */
    @SuppressWarnings("unchecked")
    public synchronized List<PendingProduct> readAll() {
        if (!Files.exists(file)) return new ArrayList<>();
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            return new ArrayList<>((List<PendingProduct>) in.readObject());
        } catch (IOException | ClassNotFoundException e) {
            throw new UncheckedIOException(new IOException("Cannot read offline store: " + e.getMessage(), e));
        }
    }

    /** Replaces the queue with the given list (an empty list clears it). */
    public synchronized void writeAll(List<PendingProduct> items) {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
                out.writeObject(new ArrayList<>(items));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Removes everything from the queue. */
    public synchronized void clear() {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @return number of queued products */
    public synchronized int size() {
        return readAll().size();
    }
}
