package it.sivieri.taskplanner.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.mock.env.MockEnvironment;

class DatabasePathInitializerTest {

    @TempDir
    Path tmp;

    @Test
    void createsTheMissingParentFolders() {
        Path db = tmp.resolve("a/b/planner.db");

        initializerFor(db).postProcessBeanFactory(new DefaultListableBeanFactory());

        assertThat(db.getParent()).isDirectory();
        assertThat(db).doesNotExist();
    }

    @Test
    void acceptsAnExistingFolder() {
        Path db = tmp.resolve("planner.db");

        initializerFor(db).postProcessBeanFactory(new DefaultListableBeanFactory());

        assertThat(tmp).isDirectory();
    }

    private static DatabasePathInitializer initializerFor(Path db) {
        DatabasePathInitializer initializer = new DatabasePathInitializer();
        initializer.setEnvironment(new MockEnvironment().withProperty("planner.db-path", db.toString()));
        return initializer;
    }
}
