package org.example;

import org.example.config.ConfigLoader;
import org.example.config.Dependency;
import org.example.config.ProjectConfig;

import javax.tools.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.Collectors;

public class Main {

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Usage: mclone <command>");
            System.out.println("Available commands: clean, compile");
            return;
        }

        ProjectConfig config = ConfigLoader.loadConfig();
        if (config == null) {
            return;
        }

        String command = args[0].toLowerCase();

        switch (command) {
            case "clean":
                System.out.println("--- mclone started: clean ---");
                executeClean(config);
                System.out.println("--- mclone finished: clean ---");
                break;
            case "compile":
                System.out.println("--- mclone started: compile ---");
                executeCompile(config);
                System.out.println("--- mclone finished: compile ---");
                break;
            case "package":
                System.out.println("--- mclone started: package ---");
                executePackage(config); // <--- ADD THIS LINE
                System.out.println("--- mclone finished: package ---");
                break;
            default:
                System.out.println("Unknown command: " + command);
        }
    }

    private static void executePackage(ProjectConfig config) {
        // 1. Prerequisite: Run the compile phase (including resolution)
        // NOTE: This will handle compilation and download/caching of dependencies.
        executeCompile(config);

        // Re-resolve dependencies to get the list of paths for packaging
        Set<Path> resolvedDependencies;
        try {
            resolvedDependencies = Resolver.resolveAll(config.getDependencies());
        } catch (IOException e) {
            System.err.println("FATAL ERROR: Could not resolve dependencies for packaging. Aborting.");
            return;
        }

        // 2. Setup Paths
        Path buildDir = Paths.get(config.getBuildDirectory());
        Path classesDir = buildDir.resolve("classes");
        Path libDir = buildDir.resolve("lib");

        String jarName = String.format("%s-%s.jar", config.getArtifactId(), config.getVersion());
        Path finalJarPath = buildDir.resolve(jarName);

        try {
            Files.createDirectories(libDir);

            // 3. Collect Dependencies (Copy JARs to the target/lib directory)
            List<String> relativeLibPaths = new ArrayList<>();
            for (Path depPath : resolvedDependencies) {
                Path targetPath = libDir.resolve(depPath.getFileName());
                Files.copy(depPath, targetPath, StandardCopyOption.REPLACE_EXISTING);
                // The classpath in the manifest needs paths relative to the JAR itself
                relativeLibPaths.add("lib/" + depPath.getFileName().toString());
            }

            // 4. Create MANIFEST.MF (Classpath and Main Class)
            Manifest manifest = new Manifest();
            manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");

            // Set Main Class
            String mainClass = config.getGroupId() + ".App"; // Assuming 'App' is the main class
            manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, mainClass);

            // Set Classpath (required for running the JAR)
            String manifestClasspath = relativeLibPaths.stream()
                    .collect(Collectors.joining(" ")); // Classpath uses space as separator

            // Include the current directory (.), so the compiled classes are found
            manifest.getMainAttributes().put(Attributes.Name.CLASS_PATH, ". " + manifestClasspath);

            // 5. Build JAR
            try (JarOutputStream jos = new JarOutputStream(Files.newOutputStream(finalJarPath), manifest)) {
                // Copy compiled classes (from target/classes) into the JAR root
                Files.walk(classesDir)
                        .filter(Files::isRegularFile)
                        .forEach(source -> {
                            // Create JarEntry using path relative to classesDir
                            Path relativePath = classesDir.relativize(source);
                            try {
                                jos.putNextEntry(new JarEntry(relativePath.toString().replace(File.separatorChar, '/')));
                                Files.copy(source, jos);
                                jos.closeEntry();
                            } catch (IOException e) {
                                throw new RuntimeException("Failed to add class file to JAR: " + source, e);
                            }
                        });
            }

            System.out.println("SUCCESS: Created artifact at " + finalJarPath.toString());

        } catch (IOException e) {
            System.err.println("FAILURE: Failed to package artifact: " + e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("FAILURE: Failed during JAR creation process: " + e.getCause().getMessage());
        }
    }

    private static void executeClean(ProjectConfig config) {
        String buildDirName = config.getBuildDirectory();
        Path buildDirPath = Paths.get(buildDirName);
        // ... (Clean logic remains the same) ...
        if (Files.exists(buildDirPath)) {
            System.out.println("Cleaning build directory: " + buildDirName);
            try {
                deleteRecursively(buildDirPath);

                if (!Files.exists(buildDirPath)) {
                    System.out.println("SUCCESS: Directory cleaned.");
                } else {
                    System.out.println("WARNING: Directory still exists after cleaning attempt.");
                }
            } catch (RuntimeException e) {
                System.err.println("ERROR during cleaning: " + e.getCause().getMessage());
            } catch (IOException e) {
                System.err.println("ERROR during cleaning: " + e.getMessage());
            }
        } else {
            System.out.println("Directory " + buildDirName + " does not exist. Nothing to clean.");
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (Files.exists(path) && Files.isDirectory(path)) {
            Files.walk(path)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            throw new RuntimeException("Could not delete " + p + ": " + e.getMessage(), e);
                        }
                    });
        }
    }

    private static void executeCompile(ProjectConfig config) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            System.err.println("FATAL ERROR: JDK not found. Compilation requires a full JDK, not just a JRE.");
            return;
        }

        // 1. Setup paths
        Path sourceDir = Paths.get(config.getSourceDirectory());
        Path buildDir = Paths.get(config.getBuildDirectory());
        Path outputDir = buildDir.resolve("classes");

        // 2. Ensure output directory exists
        try {
            Files.createDirectories(outputDir);
            System.out.println("Created output directory: " + outputDir);
        } catch (IOException e) {
            System.err.println("Failed to create output directory: " + e.getMessage());
            return;
        }

        // 3. Find all source files (.java)
        List<File> sourceFiles = new ArrayList<>();
        try {
            Files.walk(sourceDir)
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .forEach(p -> sourceFiles.add(p.toFile()));
        } catch (IOException e) {
            System.err.println("Failed to read source directory: " + e.getMessage());
            return;
        }

        if (sourceFiles.isEmpty()) {
            System.out.println("No Java source files found in " + sourceDir + ". Skipping compilation.");
            return;
        }
        System.out.println("Found " + sourceFiles.size() + " source file(s) to compile.");

        // --- Dependency Resolution (using Resolver.resolveAll) ---
        Set<Path> resolvedDependencies = Set.of();
        if (config.getDependencies() != null && !config.getDependencies().isEmpty()) {
            try {
                // *** CALL THE RECURSIVE RESOLVER ***
                resolvedDependencies = Resolver.resolveAll(config.getDependencies());
            } catch (IOException e) {
                System.err.println("FATAL ERROR: Could not resolve all dependencies. Aborting compile.");
                e.printStackTrace();
                return;
            }
        }

        // --- Build the Compiler Classpath ---
        String appClasspath = System.getProperty("java.class.path");
        String finalClasspath = appClasspath;

        String userClasspath = resolvedDependencies.stream()
                .map(Path::toString)
                .collect(Collectors.joining(File.pathSeparator));

        if (!userClasspath.isEmpty()) {
            finalClasspath += File.pathSeparator + userClasspath;
        }

        // 4. Setup compilation options
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, null);

        List<String> options = new ArrayList<>();
        options.add("-d");
        options.add(outputDir.toString());

        if (!finalClasspath.isEmpty()) {
            options.add("-classpath");
            options.add(finalClasspath);
        }

        // 5. Run the compilation task
        System.out.println("Starting compilation...");
        Iterable<? extends JavaFileObject> compilationUnits = fileManager.getJavaFileObjectsFromFiles(sourceFiles);

        JavaCompiler.CompilationTask task = compiler.getTask(
                null, fileManager, diagnostics, options, null, compilationUnits
        );

        boolean success = task.call();

        // 6. Report diagnostics
        diagnostics.getDiagnostics().forEach(diagnostic -> {
            System.err.println("Compilation Diagnostic: " + diagnostic.getKind() + " at line " + diagnostic.getLineNumber() + ": " + diagnostic.getMessage(null));
        });

        if (success) {
            System.out.println("SUCCESS: Compilation completed.");
        } else {
            System.err.println("FAILURE: Compilation failed.");
        }

        try {
            fileManager.close();
        } catch (IOException e) {
            // Ignore error
        }
    }
}