# 🔨 MiniMaven: A Custom Java Build Tool Clone

## 🚀 Project Overview
MiniMaven is a concise, functional clone of core Apache Maven functionality, implemented in **pure Java** (without using any existing build tools for the build process itself).

This project demonstrates deep understanding of Java compilation, dependency management, and file system manipulation—key skills for backend and infrastructure roles.

## 🌟 Core Features Implemented
| Feature | Description | Implementation Details |
| :--- | :--- | :--- |
| **Configuration** | Reads project setup and dependencies from a standard YAML file (`mclone.yml`). | Uses **Jackson YAML** for deserialization. |
| **Dependency Resolution** | Fetches required JAR files from Maven Central. | Uses `java.net.URL` and `java.nio.file` for downloading and caching to a local `.mclone/repository`. |
| **Transitive Dependencies**| Recursively resolves the entire dependency graph. | Parses dependency metadata (**POM XML**) using **Jackson XML** and employs a **Queue/Set** for cycle-free resolution. |
| **`compile` Goal** | Compiles project source code (`src/main/java`). | Uses the **Java Compiler API** (`javax.tools.JavaCompiler`) and dynamically builds the required classpath. |
| **`package` Goal** | Creates a final, executable JAR artifact. | Uses `java.util.jar.JarOutputStream` to bundle classes and writes a custom `MANIFEST.MF` with the `Class-Path` defined for dependencies. |

## 🛠️ How to Run
This project requires a full **JDK 23+**.

1.  **Clone the Repository:**
    ```bash
    git clone [YOUR REPO URL]
    cd MiniMaven-Builder
    ```
2.  **Configure Project:**
    Edit the provided `mclone.yml` to set your desired dependencies.
3.  **Run Goals:**
    Execute the main class directly using your IDE (or the `java` command line).
    * **Clean:** Deletes the `target` build directory.
        ```bash
        java org.example.Main clean
        ```
    * **Compile:** Resolves dependencies, compiles sources, and caches JARs.
        ```bash
        java org.example.Main compile
        ```
    * **Package:** Runs `compile`, copies dependencies to `target/lib`, and creates the final executable JAR (`target/artifact-version.jar`).
        ```bash
        java org.example.Main package
        ```

## 🔗 Project Structure
- `src/main/java/org/example/Resolver.java`: Contains all dependency fetching, caching, and recursive POM parsing logic.
- `src/main/java/org/example/Main.java`: The core build orchestrator and goal executor.
- `src/main/java/org/example/config/`: All classes for reading YAML and XML configurations.
- `mclone.yml`: The primary configuration file.