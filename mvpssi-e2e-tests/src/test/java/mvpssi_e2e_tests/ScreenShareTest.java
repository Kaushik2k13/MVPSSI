package mvpssi_e2e_tests;

import mvpssi_e2e_tests.pages.ChatPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Screen sharing between a sharer and a viewer, each in their own browser, on each protocol where
 * the behaviour works today. Broken behaviour is covered in KnownBugsTest and BUGS.md.
 */
class ScreenShareTest extends BaseTest {

    private ChatPage sharer;
    private ChatPage viewer;

    /** Sharer and viewer join the same room before the share starts. */
    private void sharerAndViewerIn(Protocol protocol, FakeScreen sharerScreen) {
        String room = uniqueRoom();
        sharer = newUser(protocol.path, sharerScreen).join(room, "alice");
        viewer = newUser(protocol.path).join(room, "bob");
        assertThat(sharer.messages().last()).hasText("bob joined the room");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Protocol.class, names = {"CANVAS", "MSE"})
    @DisplayName("Starting a share updates the button and tells everyone in the room")
    void startSharing(Protocol protocol) {
        sharerAndViewerIn(protocol, FakeScreen.ALLOW);

        sharer.clickShare();

        assertThat(sharer.shareButton()).hasText(protocol.stopLabel);
        assertThat(viewer.messages().last()).hasText("alice " + protocol.startedMessage);
    }

    @ParameterizedTest(name = "{0} ({1})")
    @CsvSource({
            "CANVAS, ALLOW",
            "MSE,    ALLOW_WITH_AUDIO"
    })
    @DisplayName("The viewer receives and displays the sharer's screen")
    void viewerSeesScreen(Protocol protocol, FakeScreen screen) {
        sharerAndViewerIn(protocol, screen);

        sharer.clickShare();

        viewer.waitForSharedScreen(protocol.viewerSelector);
    }

    @ParameterizedTest(name = "{0} ({1})")
    @CsvSource({
            "CANVAS, ALLOW",
            "MSE,    ALLOW_WITH_AUDIO"
    })
    @DisplayName("Stopping the share hides it for the viewer and resets the button")
    void stopSharing(Protocol protocol, FakeScreen screen) {
        sharerAndViewerIn(protocol, screen);
        sharer.clickShare();
        viewer.waitForSharedScreen(protocol.viewerSelector);

        sharer.clickShare();

        assertThat(sharer.shareButton()).hasText(protocol.shareLabelAfterStop);
        assertThat(viewer.messages().last()).hasText("alice " + protocol.stoppedMessage);
        assertThat(viewer.page().locator(protocol.viewerSelector)).isHidden();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Protocol.class, names = {"CANVAS", "MSE"})
    @DisplayName("Ending the share from the browser's own 'Stop sharing' bar stops it in the app")
    void browserStopBar(Protocol protocol) {
        sharerAndViewerIn(protocol, FakeScreen.ALLOW);
        sharer.clickShare();
        assertThat(sharer.shareButton()).hasText(protocol.stopLabel);

        sharer.stopSharingFromBrowser();

        assertThat(sharer.shareButton()).hasText(protocol.shareLabelAfterStop);
        assertThat(viewer.messages().last()).hasText("alice " + protocol.stoppedMessage);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            CANVAS | Screen sharing failed. Please allow screen access.
            MSE    | Screen sharing failed. Please allow screen access.
            WEBRTC | Screen sharing permission denied. Please click "Share" and allow access.
            """)
    @DisplayName("Denying screen access shows an error and shares nothing")
    void permissionDenied(Protocol protocol, String expectedAlert) {
        sharerAndViewerIn(protocol, FakeScreen.DENY);

        String alert = sharer.clickShareExpectingAlert();

        assertEquals(expectedAlert, alert);
        assertThat(sharer.shareButton()).hasText("Share");
        // The viewer got no "started sharing" message: the last message is still the join.
        assertThat(viewer.messages().last()).hasText("bob joined the room");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Protocol.class, names = {"CANVAS", "WEBRTC"})
    @DisplayName("A user who joins during a share also sees the screen")
    void lateJoinerSeesScreen(Protocol protocol) {
        String room = uniqueRoom();
        sharer = newUser(protocol.path).join(room, "alice");
        sharer.clickShare();
        assertThat(sharer.shareButton()).hasText(protocol.stopLabel);

        viewer = newUser(protocol.path).join(room, "bob");

        viewer.waitForSharedScreen(protocol.viewerSelector);
    }

    @Test
    @DisplayName("WebRTC: stopping the share hides it for a viewer who joined during the share")
    void webRtcStopForLateJoiner() {
        String room = uniqueRoom();
        sharer = newUser(Protocol.WEBRTC.path).join(room, "alice");
        sharer.clickShare();
        viewer = newUser(Protocol.WEBRTC.path).join(room, "bob");
        viewer.waitForSharedScreen(Protocol.WEBRTC.viewerSelector);

        sharer.clickShare();

        assertThat(sharer.shareButton()).hasText(Protocol.WEBRTC.shareLabelAfterStop);
        assertThat(viewer.messages().last()).hasText("alice " + Protocol.WEBRTC.stoppedMessage);
        assertThat(viewer.page().locator("#videoContainer")).isHidden();
    }
}
