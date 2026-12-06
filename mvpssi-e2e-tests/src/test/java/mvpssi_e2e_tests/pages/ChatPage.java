package mvpssi_e2e_tests.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.concurrent.atomic.AtomicReference;

/** The chat UI. All four protocol pages (canvas, MSE, HLS, WebRTC) share the same elements. */
public class ChatPage {

    private final Page page;
    private final String baseUrl;

    public ChatPage(Page page, String baseUrl) {
        this.page = page;
        this.baseUrl = baseUrl;
    }

    public Page page() {
        return page;
    }

    public ChatPage open(String path) {
        page.navigate(baseUrl + path);
        return this;
    }

    public ChatPage fillJoinForm(String room, String name) {
        page.locator("#roomInput").fill(room);
        page.locator("#nameInput").fill(name);
        return this;
    }

    public ChatPage join(String room, String name) {
        fillJoinForm(room, name);
        page.locator("#joinBtn").click();
        return this;
    }

    /** Clicks Join and returns the text of the browser alert it shows. */
    public String joinExpectingAlert() {
        AtomicReference<String> alert = new AtomicReference<>();
        page.onceDialog(dialog -> {
            alert.set(dialog.message());
            dialog.accept();
        });
        page.locator("#joinBtn").click();
        return alert.get();
    }

    public ChatPage send(String message) {
        page.locator("#messageInput").fill(message);
        page.locator("#sendBtn").click();
        return this;
    }

    public ChatPage sendWithEnter(String message) {
        page.locator("#messageInput").fill(message);
        page.locator("#messageInput").press("Enter");
        return this;
    }

    /** Clicks Leave and answers the "Are you sure?" confirmation. */
    public ChatPage leave(boolean confirm) {
        page.onceDialog(dialog -> {
            if (confirm) {
                dialog.accept();
            } else {
                dialog.dismiss();
            }
        });
        page.locator("#leaveBtn").click();
        return this;
    }

    public Locator joinForm() {
        return page.locator("#joinContainer");
    }

    public Locator chatRoom() {
        return page.locator("#chatContainer");
    }

    public Locator roomTitle() {
        return page.locator("#roomTitle");
    }

    public Locator onlineUsers() {
        return page.locator("#usersList .user-item");
    }

    public Locator messages() {
        return page.locator("#messages .message");
    }

    public Locator messageInput() {
        return page.locator("#messageInput");
    }

    // ---------- Screen sharing ----------

    public Locator shareButton() {
        return page.locator("#shareBtn");
    }

    public ChatPage clickShare() {
        shareButton().click();
        return this;
    }

    /** Clicks Share and returns the text of the alert the page shows (used when sharing fails). */
    public String clickShareExpectingAlert() {
        AtomicReference<String> alert = new AtomicReference<>();
        page.onceDialog(dialog -> {
            alert.set(dialog.message());
            dialog.accept();
        });
        shareButton().click();
        page.waitForCondition(() -> alert.get() != null);
        return alert.get();
    }

    /** Simulates the browser's own "Stop sharing" bar, which ends the screen track. */
    public void stopSharingFromBrowser() {
        page.evaluate("() => window.__fakeScreen.getVideoTracks()[0].dispatchEvent(new Event('ended'))");
    }

    /**
     * Waits until the viewer element (img or video) shows the fake screen's red background,
     * proving the sharer's screen really arrived and is being drawn.
     */
    public void waitForSharedScreen(String viewerSelector) {
        page.waitForFunction("""
                selector => {
                  const el = document.querySelector(selector);
                  if (!el) return false;
                  const width = el.videoWidth || el.naturalWidth;
                  const height = el.videoHeight || el.naturalHeight;
                  if (!width || !height || getComputedStyle(el).display === 'none') return false;
                  const canvas = document.createElement('canvas');
                  canvas.width = width;
                  canvas.height = height;
                  const ctx = canvas.getContext('2d');
                  ctx.drawImage(el, 0, 0, width, height);
                  const [r, g, b] = ctx.getImageData(10, 10, 1, 1).data;
                  return r > 180 && g < 90 && b < 90;
                }
                """, viewerSelector, new Page.WaitForFunctionOptions().setTimeout(15_000));
    }
}
