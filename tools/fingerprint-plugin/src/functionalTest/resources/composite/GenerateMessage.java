package sample;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@SupportedAnnotationTypes("*")
public class GenerateMessage extends AbstractProcessor {
    private boolean generated;

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round) {
        if (generated || round.processingOver()) return false;
        generated = true;
        try (var input = getClass().getResourceAsStream("/processor.txt");
             var output = processingEnv.getFiler().createSourceFile("Generated").openWriter()) {
            String message = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            output.write("class Generated { static final String MESSAGE = \"" + message + "\"; }");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return false;
    }
}
