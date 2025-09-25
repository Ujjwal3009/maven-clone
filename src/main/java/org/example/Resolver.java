// src/org/example/Resolver.java

package org.example;

import org.example.config.Dependency;
import org.example.config.PomModel;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import java.io.IOException;
import java.net.URL;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

public class Resolver {
    private static final String REPO_BASE_URL = "https://repo1.maven.org/maven2/";
    private static final Path LOCAL_REPO_BASE = Paths.get(System.getProperty("user.home"), ".mclone", "repository");

    /**
     * Resolves a single dependency: checks cache, downloads JAR, and returns its local path.
     */
    public static Path resolveSingle(Dependency dep) throws IOException {
        String artifactPath = dep.getArtifactPath();
        Path localPath = LOCAL_REPO_BASE.resolve(artifactPath);

        if (Files.exists(localPath)) {
            System.out.println("[Resolve] Found in local cache: " + dep.getArtifactId());
            return localPath;
        }

        String remoteUrl = REPO_BASE_URL + artifactPath;
        System.out.println("[Resolve] Downloading JAR: " + dep.getArtifactId());

        try {
            Files.createDirectories(localPath.getParent());
            URL url = new URL(remoteUrl);
            try (var inputStream = url.openStream()) {
                Files.copy(inputStream, localPath, StandardCopyOption.REPLACE_EXISTING);
            }
            System.out.println("[Resolve] Successfully downloaded and cached JAR.");
            return localPath;
        } catch (IOException e) {
            System.err.println("[Resolve] ERROR: Failed to download JAR " + dep.getArtifactId() + " from " + remoteUrl + ": " + e.getMessage());
            throw e; // Propagate failure
        }
    }

    /**
     * Downloads and parses the POM file to find transitive dependencies.
     */
    private static List<Dependency> resolveTransitives(Dependency dep) {
        String pomPath = dep.getPomPath();
        String remoteUrl = REPO_BASE_URL + pomPath;
        Path localPomPath = LOCAL_REPO_BASE.resolve(pomPath);

        try {
            // 1. Download POM file
            if (!Files.exists(localPomPath)) {
                System.out.println("[Resolve] Downloading POM for transitives: " + dep.getArtifactId());
                Files.createDirectories(localPomPath.getParent());
                URL url = new URL(remoteUrl);
                try (var inputStream = url.openStream()) {
                    Files.copy(inputStream, localPomPath, StandardCopyOption.REPLACE_EXISTING);
                }
            } else {
                System.out.println("[Resolve] POM found in cache: " + dep.getArtifactId());
            }

            // 2. Parse POM file
            XmlMapper xmlMapper = new XmlMapper();
            PomModel pom = xmlMapper.readValue(localPomPath.toFile(), PomModel.class);

            // 3. Return transitive dependencies
            // Note: In a real Maven clone, you must also handle version interpolation here.
            return pom.getTransitiveDependencies();

        } catch (IOException e) {
            // Ignore common 404s for older/custom POMs that don't exist
            System.out.println("[Resolve] WARN: Could not download/parse POM for " + dep.getArtifactId() + ". Skipping transitives.");
            return Collections.emptyList();
        }
    }

    /**
     * Recursively resolves a list of dependencies, handling transitives, duplicates, and cycles.
     */
    public static Set<Path> resolveAll(List<Dependency> initialDependencies) throws IOException {
        // Queue of dependencies to be resolved
        Queue<Dependency> resolutionQueue = new ArrayDeque<>(initialDependencies);

        // Final set of unique JAR paths to return
        Set<Path> resolvedJarPaths = new HashSet<>();

        // Set to track unique artifacts processed (groupId:artifactId:version)
        Set<String> processedArtifactKeys = new HashSet<>();

        while (!resolutionQueue.isEmpty()) {
            Dependency currentDep = resolutionQueue.poll();

            String artifactKey = currentDep.getGroupId() + ":" + currentDep.getArtifactId() + ":" + currentDep.getVersion();

            if (processedArtifactKeys.contains(artifactKey)) {
                continue;
            }

            // 1. Resolve the current dependency (download JAR)
            Path jarPath = resolveSingle(currentDep);

            // If the jar resolved successfully, add it and process its POM
            if (jarPath != null) {
                resolvedJarPaths.add(jarPath);

                // 2. Find and resolve its transitive dependencies
                List<Dependency> transitives = resolveTransitives(currentDep);

                // 3. Add transitives to the queue for the next iteration
                for (Dependency transitiveDep : transitives) {
                    // Critical: Skip transitives with no version (requires advanced version resolution)
                    if (transitiveDep.getVersion() != null) {
                        resolutionQueue.add(transitiveDep);
                    }
                }

                processedArtifactKeys.add(artifactKey);
            }
        }

        return resolvedJarPaths;
    }
}