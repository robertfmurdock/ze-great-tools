package sample;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public class Example implements Plugin<Project> {
    public void apply(Project project) {
        try (var stream = getClass().getResourceAsStream("/request.txt")) {
            String request = new String(stream.readAllBytes(), StandardCharsets.UTF_8).trim();
            if (request.equals("logs")) {
                project.getTasks().register("logExample", task -> task.doLast(t -> t.getLogger().quiet("logging enabled")));
            } else {
                project.getDependencies().add("annotationProcessor", request);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
