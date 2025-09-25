// src/main/java/App.java
import com.google.common.collect.ImmutableList; // Class from Guava

public class App {
    public static void main(String[] args) {
        System.out.println("mClone project running!");

        // Use Guava to prove the dependency was loaded
        ImmutableList<String> list = ImmutableList.of("A", "B", "C");
        System.out.println("Guava list size: " + list.size());
    }
}