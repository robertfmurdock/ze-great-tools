import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class ReadOutputs {
    public static void main(String[] args) throws IOException {
        System.out.println(Generated.MESSAGE);
        try (var source = ReadOutputs.class.getResourceAsStream("/library.txt")) {
            System.out.println(new String(source.readAllBytes(), StandardCharsets.UTF_8));
        }
    }
}
