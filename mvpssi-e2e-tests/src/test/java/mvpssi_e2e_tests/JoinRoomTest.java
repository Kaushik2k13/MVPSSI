package mvpssi_e2e_tests;

import mvpssi_e2e_tests.pages.ChatPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

class JoinRoomTest extends BaseTest {

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/index.html", "/index-mse.html", "/index-hls.html", "/index-webrtc.html"})
    @DisplayName("Joining a room shows the room, the user and a join message")
    void joinRoom(String protocolPage) {
        String room = uniqueRoom();
        ChatPage alice = newUser(protocolPage).join(room, "alice");

        assertThat(alice.chatRoom()).isVisible();
        assertThat(alice.joinForm()).isHidden();
        assertThat(alice.roomTitle()).hasText("Room: " + room);
        assertThat(alice.onlineUsers()).hasText(new String[] {"alice"});
        assertThat(alice.messages().last()).hasText("alice joined the room");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            missing name      | my-room | ''
            missing room      | ''      | alice
            only spaces       | '   '   | '   '
            """)
    @DisplayName("Join form requires both a room and a name")
    void joinValidation(String scenario, String room, String name) {
        ChatPage user = newUser("/index.html").fillJoinForm(room, name);

        String alert = user.joinExpectingAlert();

        assertEquals("Please enter both room ID and your name.", alert);
        assertThat(user.joinForm()).isVisible();
        assertThat(user.chatRoom()).isHidden();
    }
}
