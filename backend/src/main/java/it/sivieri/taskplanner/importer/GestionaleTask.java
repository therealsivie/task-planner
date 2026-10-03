package it.sivieri.taskplanner.importer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Il sottoinsieme di un task importato che ci serve; il resto del JSON è ignorato. */
@JsonIgnoreProperties(ignoreUnknown = true)
record GestionaleTask(String id, String title, Project project, String status, String url) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Project(String name) {
    }

    String projectName() {
        return project == null ? null : project.name();
    }
}
