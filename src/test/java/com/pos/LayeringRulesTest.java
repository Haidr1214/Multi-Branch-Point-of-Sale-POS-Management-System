package com.pos;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import org.junit.jupiter.api.Test;

/**
 * Enforces the layered architecture by scanning the import statements of the source files:
 * Presentation -> Business -> Data, never the other way round and never skipping a layer.
 */
class LayeringRulesTest {
    private static final Path ROOT = Paths.get("src/main/java/com/pos");

    private List<String> importsOf(String layer) throws IOException {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(ROOT.resolve(layer))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList())) {
                for (String line : Files.readAllLines(f)) {
                    if (line.startsWith("import ")) found.add(f.getFileName() + ": " + line);
                }
            }
        }
        return found;
    }

    private void assertNoImport(String layer, String... forbiddenPrefixes) throws IOException {
        for (String imp : importsOf(layer)) {
            for (String bad : forbiddenPrefixes) {
                assertFalse(imp.contains("import " + bad) || imp.contains("import static " + bad),
                        layer + " layer must not depend on " + bad + " -> " + imp);
            }
        }
    }

    @Test
    void presentationNeverTouchesTheDataLayerOrSqlOrHibernate() throws IOException {
        assertNoImport("presentation", "com.pos.data", "java.sql", "org.hibernate", "jakarta.persistence", "com.mysql");
    }

    @Test
    void businessLayerHasNoUiCode() throws IOException {
        assertNoImport("business", "javafx", "com.pos.presentation");
    }

    @Test
    void businessLayerHasNoSqlOrHibernate() throws IOException {
        assertNoImport("business", "java.sql", "org.hibernate", "jakarta.persistence", "com.mysql");
    }

    @Test
    void dataLayerDoesNotKnowBusinessOrUi() throws IOException {
        assertNoImport("data", "javafx", "com.pos.presentation", "com.pos.business");
    }

    @Test
    void modelDependsOnNothingInTheApplication() throws IOException {
        assertNoImport("model", "javafx", "com.pos.presentation", "com.pos.business", "com.pos.data");
    }

    @Test
    void controllersOnlyUseServiceInterfacesNotImplementations() throws IOException {
        assertNoImport("presentation", "com.pos.business.service.impl");
    }
}
