// src/org/example/config/PomModel.java

package org.example.config;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import java.util.List;
import java.util.Collections;

@JacksonXmlRootElement(localName = "project")
public class PomModel {

    // Inner class to handle the <dependencies> block wrapping multiple <dependency> tags
    public static class DependencyList {
        // useWrapping=false tells Jackson to map the inner elements directly to the List
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "dependency")
        private List<Dependency> dependency;

        public List<Dependency> getDependency() {
            return dependency;
        }
    }

    // Maps the top-level <dependencies> block inside <project>
    @JacksonXmlProperty(localName = "dependencies")
    private DependencyList dependencies;

    /**
     * Retrieves the transitive dependencies listed in the POM.
     * @return A list of Dependency objects, or an empty list.
     */
    public List<Dependency> getTransitiveDependencies() {
        if (dependencies != null && dependencies.getDependency() != null) {
            return dependencies.getDependency();
        }
        return Collections.emptyList();
    }
}