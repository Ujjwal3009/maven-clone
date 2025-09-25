package org.example.config;

// src/com/mclone/config/ProjectConfig.java


import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// Note: Jackson annotations (like @JsonProperty) are not strictly necessary
// if field names match the YAML keys, but they are good practice.
public class ProjectConfig {

    // Map YAML's 'group-id' to Java's 'groupId'
    @JsonProperty("group-id")
    private String groupId;

    // Map YAML's 'artifact-id' to Java's 'artifactId'
    @JsonProperty("artifact-id")
    private String artifactId;

    // The others already match or don't use a hyphen, but use annotations for consistency
    @JsonProperty("version")
    private String version;

    @JsonProperty("build-directory")
    private String buildDirectory;

    @JsonProperty("source-directory")
    private String sourceDirectory = "src/main/java";
    private List<Dependency> dependencies;

    // ----------------- Getters and Setters -----------------
    // Note: Jackson requires a no-argument constructor and setters for deserialization.

    public ProjectConfig() {
        // Default constructor for Jackson
    }

    // Include getters and setters for all fields...
    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }

    public String getArtifactId() { return artifactId; }
    public void setArtifactId(String artifactId) { this.artifactId = artifactId; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getBuildDirectory() { return buildDirectory; }
    public void setBuildDirectory(String buildDirectory) { this.buildDirectory = buildDirectory; }

    public String getSourceDirectory() { return sourceDirectory; }
    public void setSourceDirectory(String sourceDirectory) { this.sourceDirectory = sourceDirectory; }

    public List<Dependency> getDependencies() { return dependencies; }
    public void setDependencies(List<Dependency> dependencies) { this.dependencies = dependencies; }
}
