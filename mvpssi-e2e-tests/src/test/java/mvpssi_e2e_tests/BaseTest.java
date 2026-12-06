package mvpssi_e2e_tests;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Tracing;
import mvpssi_e2e_tests.pages.ChatPage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One browser per test class. Every simulated user gets its own browser context, so a single
 * test can run several users side by side (separate sockets, cookies and storage).
 * When a test fails, a Playwright trace for each user is saved to target/traces.
 */
public abstract class BaseTest {

    protected static final String BASE_URL = AppServer.BASE_URL;
    private static final boolean HEADLESS =
            Boolean.parseBoolean(System.getProperty("headless", "true"));

    private static Playwright playwright;
    private static Browser browser;

    private final List<BrowserContext> contexts = new ArrayList<>();

    @BeforeAll
    static void launchBrowser() {
        AppServer.ensureRunning();
        playwright = Playwright.create();
        browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(HEADLESS));
    }

    @AfterAll
    static void closeBrowser() {
        playwright.close();
    }

    /** Opens a new, isolated browser session: one simulated user who allows screen sharing. */
    protected Page newUserPage() {
        return newUserPage(FakeScreen.ALLOW);
    }

    protected Page newUserPage(FakeScreen screen) {
        BrowserContext context = browser.newContext();
        context.addInitScript(screen.initScript());
        context.tracing().start(new Tracing.StartOptions()
                .setScreenshots(true)
                .setSnapshots(true)
                .setSources(true));
        contexts.add(context);
        return context.newPage();
    }

    /** Opens a chat page for a new user on the given protocol page, e.g. "/index.html". */
    protected ChatPage newUser(String path) {
        return newUser(path, FakeScreen.ALLOW);
    }

    protected ChatPage newUser(String path, FakeScreen screen) {
        return new ChatPage(newUserPage(screen), BASE_URL).open(path);
    }

    /** Unique room name so tests never see each other's users on the shared server. */
    protected static String uniqueRoom() {
        return "room-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @RegisterExtension
    final AfterTestExecutionCallback saveTracesOnFailure = ext -> {
        boolean failed = ext.getExecutionException().isPresent();
        String name = ext.getRequiredTestClass().getSimpleName() + "-"
                + ext.getRequiredTestMethod().getName() + "-"
                + Integer.toHexString(ext.getUniqueId().hashCode());
        for (int i = 0; i < contexts.size(); i++) {
            if (failed) {
                contexts.get(i).tracing().stop(new Tracing.StopOptions()
                        .setPath(Paths.get("target", "traces", name + "-user" + (i + 1) + ".zip")));
            } else {
                contexts.get(i).tracing().stop();
            }
        }
    };

    @AfterEach
    void closeContexts() {
        contexts.forEach(BrowserContext::close);
        contexts.clear();
    }
}
