package mvpssi_e2e_tests;

import com.microsoft.playwright.Page;
import mvpssi_e2e_tests.pages.ChatPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Each test describes the CORRECT behaviour for a bug found while writing this suite,
 * so it fails until the bug is fixed. Tagged "known-bug" and skipped in the normal run;
 * run them with: mvn test -Pknown-bugs. See BUGS.md for the bug reports.
 */
@Tag("known-bug")
class KnownBugsTest extends BaseTest {

    // ---------- Screen sharing ----------

    @Test
    @DisplayName("BUG-1: WebRTC share reaches viewers who are already in the room")
    void webRtcShareReachesViewers() {
        String room = uniqueRoom();
        ChatPage sharer = newUser(Protocol.WEBRTC.path).join(room, "alice");
        ChatPage viewer = newUser(Protocol.WEBRTC.path).join(room, "bob");
        assertThat(sharer.messages().last()).hasText("bob joined the room");

        sharer.clickShare();

        assertThat(viewer.messages().last()).hasText("alice " + Protocol.WEBRTC.startedMessage);
        viewer.waitForSharedScreen(Protocol.WEBRTC.viewerSelector);
    }

    @Test
    @DisplayName("BUG-2: MSE share works when the screen is shared without audio")
    void mseShareWithoutAudio() {
        String room = uniqueRoom();
        ChatPage sharer = newUser(Protocol.MSE.path, FakeScreen.ALLOW).join(room, "alice");
        ChatPage viewer = newUser(Protocol.MSE.path).join(room, "bob");
        assertThat(sharer.messages().last()).hasText("bob joined the room");

        sharer.clickShare();

        viewer.waitForSharedScreen(Protocol.MSE.viewerSelector);
    }

    @Test
    @DisplayName("BUG-3: MSE share is visible to a user who joins during the share")
    void mseLateJoiner() {
        String room = uniqueRoom();
        ChatPage sharer = newUser(Protocol.MSE.path, FakeScreen.ALLOW_WITH_AUDIO).join(room, "alice");
        sharer.clickShare();
        assertThat(sharer.shareButton()).hasText(Protocol.MSE.stopLabel);

        ChatPage viewer = newUser(Protocol.MSE.path).join(room, "bob");

        viewer.waitForSharedScreen(Protocol.MSE.viewerSelector);
    }

    @Test
    @DisplayName("BUG-4: HLS stream plays for the viewer")
    void hlsStreamPlays() {
        String room = uniqueRoom();
        ChatPage sharer = newUser(Protocol.HLS.path).join(room, "alice");
        ChatPage viewer = newUser(Protocol.HLS.path).join(room, "bob");
        assertThat(sharer.messages().last()).hasText("bob joined the room");

        sharer.clickShare();

        assertThat(viewer.messages().last()).hasText("alice " + Protocol.HLS.startedMessage);
        assertThat(viewer.page().locator(Protocol.HLS.viewerSelector)).isVisible();
    }

    @ParameterizedTest(name = "{0} ({1})")
    @CsvSource({
            "CANVAS, ALLOW",
            "MSE,    ALLOW_WITH_AUDIO"
    })
    @DisplayName("BUG-5: when the sharer leaves during a share, the viewer's screen is cleared")
    void sharerLeavesDuringShare(Protocol protocol, FakeScreen screen) {
        String room = uniqueRoom();
        ChatPage sharer = newUser(protocol.path, screen).join(room, "alice");
        ChatPage viewer = newUser(protocol.path).join(room, "bob");
        assertThat(sharer.messages().last()).hasText("bob joined the room");
        sharer.clickShare();
        viewer.waitForSharedScreen(protocol.viewerSelector);

        sharer.leave(true);

        assertThat(viewer.messages().last()).hasText("alice left the room");
        assertThat(viewer.page().locator(protocol.viewerSelector)).isHidden();
    }

    @Test
    @DisplayName("BUG-5 (WebRTC): when the sharer leaves during a share, the viewer's screen is cleared")
    void sharerLeavesDuringShareWebRtc() {
        String room = uniqueRoom();
        ChatPage sharer = newUser(Protocol.WEBRTC.path).join(room, "alice");
        sharer.clickShare();
        // Joining after the share started is the only way a WebRTC viewer gets the screen today (BUG-1).
        ChatPage viewer = newUser(Protocol.WEBRTC.path).join(room, "bob");
        viewer.waitForSharedScreen(Protocol.WEBRTC.viewerSelector);

        sharer.leave(true);

        assertThat(viewer.messages().last()).hasText("alice left the room");
        assertThat(viewer.page().locator("#videoContainer")).isHidden();
    }

    // ---------- Chat and rooms ----------

    @Test
    @DisplayName("BUG-6: chat messages are shown as text, not run as HTML")
    void messagesAreNotRenderedAsHtml() {
        String room = uniqueRoom();
        ChatPage alice = newUser("/index.html").join(room, "alice");
        ChatPage bob = newUser("/index.html").join(room, "bob");
        assertThat(alice.messages().last()).hasText("bob joined the room");

        alice.send("<b id=\"injected\">bold</b>");

        assertThat(bob.messages().last()).hasText("alice: <b id=\"injected\">bold</b>");
        assertThat(bob.page().locator("#messages #injected")).hasCount(0);
    }

    @Test
    @DisplayName("BUG-7: 'Quick Start with Canvas' opens the canvas page")
    void quickStartOpensCanvas() {
        Page page = newUserPage();
        page.navigate(BASE_URL + "/protocol-selector.html");

        page.locator(".quick-start-btn").click();

        assertThat(page).hasURL(BASE_URL + "/index.html");
    }

    @Test
    @DisplayName("BUG-8: a user can join a room again after leaving")
    void rejoinAfterLeaving() {
        String room = uniqueRoom();
        ChatPage alice = newUser("/index.html").join(room, "alice");
        alice.leave(true);
        assertThat(alice.joinForm()).isVisible();

        alice.join(room, "alice");

        assertThat(alice.chatRoom()).isVisible();
        assertThat(alice.roomTitle()).hasText("Room: " + room);
    }

    @Test
    @DisplayName("BUG-9: when one of two users with the same name leaves, the other stays listed")
    void duplicateNamesOnLeave() {
        String room = uniqueRoom();
        ChatPage observer = newUser("/index.html").join(room, "observer");
        newUser("/index.html").join(room, "sam");
        ChatPage secondSam = newUser("/index.html").join(room, "sam");
        assertThat(observer.messages().last()).hasText("sam joined the room");

        secondSam.leave(true);

        assertThat(observer.messages().last()).hasText("sam left the room");
        assertThat(observer.onlineUsers()).hasText(new String[] {"observer", "sam"});
    }
}
