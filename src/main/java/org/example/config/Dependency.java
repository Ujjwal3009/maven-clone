package org.example.config;
// src/com/mclone/config/Dependency.java



import com.fasterxml.jackson.annotation.JsonProperty;

public class Dependency {

    private String classifier = "jar";
    // Note: Dependencies often use group-id and artifact-id in config files
    @JsonProperty("group-id")
    private String groupId;

    @JsonProperty("artifact-id")
    private String artifactId;

    private String version;

    // Default constructor for Jackson
    public Dependency() {}

    // Getters and Setters (using camelCase)
    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }

    public String getArtifactId() { return artifactId; }
    public void setArtifactId(String artifactId) { this.artifactId = artifactId; }

    public String getClassifier() { return classifier; }
    public void setClassifier(String classifier) { this.classifier = classifier; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    // ... (Add getters/setters for artifactId and version) ...

    // Utility method to get the Maven path structure (e.g., com/google/guava/guava/33.1.0/guava-33.1.0.jar)
    public String getArtifactPath() {

        // Determine the version path segment (e.g., "33.5.0" or "33.5.0-jre")
        String versionPath = this.version;
        if (classifier != null && !classifier.isBlank()) {
            versionPath += "-" + classifier;
        }

        // Determine the artifact filename (e.g., "guava-33.5.0.jar" or "guava-33.5.0-jre.jar")
        String artifactFilename = artifactId + "-" + this.version;
        if (classifier != null && !classifier.isBlank()) {
            artifactFilename += "-" + classifier;
        }
        artifactFilename += ".jar";

        // Assemble the full path: group/artifact/VERSION_PATH/FILENAME
        String path = groupId.replace('.', '/') + "/" +
                artifactId + "/" +
                versionPath + "/" +
                artifactFilename;

        return path;
    }

    public String getPomPath() {
        // Determine the version path segment (e.g., "33.5.0-jre")
        String versionPath = this.version;
        if (classifier != null && !classifier.isBlank()) {
            versionPath += "-" + classifier;
        }

        // The POM filename (e.g., guava-33.5.0.pom)
        String pomFilename = artifactId + "-" + this.version + ".pom";

        // Assemble the full path: group/artifact/VERSION_PATH/FILENAME
        return groupId.replace('.', '/') + "/" +
                artifactId + "/" +
                versionPath + "/" +
                pomFilename;
    }
}