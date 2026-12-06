package mvpssi_e2e_tests;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Starts the MVPSSI Node.js server (../server.js) once for the whole test run and stops it
 * when the JVM exits. If something is already serving on the port (for example the app
 * started by hand with npm start), that server is reused instead.
 */
final class AppServer {

    static final String BASE_URL = System.getProperty("baseUrl", "http://localhost:3000");

    private static boolean started;

    private AppServer() {
    }

    static synchronized void ensureRunning() {
        if (started || isUp()) {
            started = true;
            return;
        }
        try {
            File appDir = new File(System.getProperty("appDir", "..")).getCanonicalFile();
            new File("target").mkdirs();
            Process process = new ProcessBuilder("node", "server.js")
                    .directory(appDir)
                    .redirectErrorStream(true)
                    .redirectOutput(new File("target", "server.log"))
                    .start();
            Runtime.getRuntime().addShutdownHook(new Thread(process::destroy));

            long deadline = System.currentTimeMillis() + 15_000;
            while (!isUp()) {
                if (!process.isAlive() || System.currentTimeMillis() > deadline) {
                    throw new IllegalStateException("MVPSSI server did not start; see target/server.log");
                }
                Thread.sleep(200);
            }
            started = true;
        } catch (IOException e) {
            throw new IllegalStateException("Could not start the MVPSSI server with node", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static boolean isUp() {
        try {
            // HTTP/1.1 on purpose: Socket.IO drops the HTTP/2 upgrade request Java sends by default.
            HttpResponse<Void> response = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build().send(
                    HttpRequest.newBuilder(URI.create(BASE_URL + "/protocol-selector.html"))
                            .timeout(Duration.ofSeconds(2)).build(),
                    HttpResponse.BodyHandlers.discarding());
            return response.statusCode() == 200;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
