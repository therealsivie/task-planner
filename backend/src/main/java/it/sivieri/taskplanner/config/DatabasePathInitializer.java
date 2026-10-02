package it.sivieri.taskplanner.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * SQLite crea il file del database ma non la cartella che lo contiene: la creiamo prima
 * che qualunque bean (DataSource, Flyway) apra una connessione.
 *
 * <p>Un BeanFactoryPostProcessor gira prima che venga creato qualunque bean. Per lo stesso motivo
 * non può ricevere dipendenze dal costruttore: l'Environment gli arriva da {@link EnvironmentAware}.
 */
@Component
public class DatabasePathInitializer implements BeanFactoryPostProcessor, EnvironmentAware {

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        Path parent = Path.of(environment.getRequiredProperty("planner.db-path")).toAbsolutePath().getParent();
        try {
            Files.createDirectories(parent);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossibile creare la cartella del database " + parent, e);
        }
    }
}
