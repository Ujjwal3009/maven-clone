package org.example.config;

// src/com/mclone/config/ConfigLoader.java



import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.File;
import java.io.IOException;

public class ConfigLoader {

    private static final String CONFIG_FILENAME = "mclone.yml";

    public static ProjectConfig loadConfig() {
        File configFile = new File(CONFIG_FILENAME);

        if (!configFile.exists()) {
            System.err.println("Error: Project configuration file '" + CONFIG_FILENAME + "' not found.");
            // Return a default config or null to signal failure
            return null;
        }

        // Use the YAMLFactory for YAML files
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        try {
            System.out.println("Reading configuration from " + CONFIG_FILENAME + "...");
            // Read the file and map it directly to the ProjectConfig class
            ProjectConfig config = mapper.readValue(configFile, ProjectConfig.class);
            System.out.println("Project: " + config.getArtifactId() + " v" + config.getVersion());
            return config;
        } catch (IOException e) {
            System.err.println("Error parsing configuration file: " + e.getMessage());
            return null;
        }
    }
}