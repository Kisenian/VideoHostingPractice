import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));

        try {
            Class.forName("org.sqlite.JDBC");
            VideoHosting app = new VideoHosting();
            app.start();
        } catch (Exception e) {
            System.err.println("[Критическая ошибка] " + e.getMessage());
            e.printStackTrace();
        }
    }
}