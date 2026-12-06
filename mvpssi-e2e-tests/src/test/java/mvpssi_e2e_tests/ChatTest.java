package mvpssi_e2e_tests;

import mvpssi_e2e_tests.pages.ChatPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Real-time behaviour between several users, each in their own browser context. */
class ChatTest extends BaseTest {

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/index.html", "/index-mse.html", "/index-hls.html", "/index-webrtc.html"})
    @DisplayName("Two users in a room see each other and exchange messages")
    void usersExchangeMessages(String protocolPage) {
        String room = uniqueRoom();
        ChatPage alice = newUser(protocolPage).join(room, "alice");
        ChatPage bob = newUser(protocolPage).join(room, "bob");

        assertThat(alice.messages().last()).hasText("bob joined the room");
        assertThat(alice.onlineUsers()).hasText(new String[] {"alice", "bob"});
        assertThat(bob.onlineUsers()).hasText(new String[] {"alice", "bob"});

        alice.send("Hi Bob");
        assertThat(bob.messages().last()).hasText("alice: Hi Bob");
        assertThat(alice.messages().last()).hasText("alice: Hi Bob");
        assertThat(alice.messageInput()).isEmpty();

        bob.sendWithEnter("Hi Alice");
        assertThat(alice.messages().last()).hasText("bob: Hi Alice");
        assertThat(bob.messageInput()).isEmpty();
    }

    @Test
    @DisplayName("Messages stay inside their own room")
    void roomsAreIsolated() {
        String room = uniqueRoom();
        ChatPage alice = newUser("/index.html").join(room, "alice");
        ChatPage bob = newUser("/index.html").join(room, "bob");
        ChatPage carol = newUser("/index.html").join(uniqueRoom(), "carol");

        alice.send("Only for room members");
        assertThat(bob.messages().last()).hasText("alice: Only for room members");

        assertThat(carol.onlineUsers()).hasText(new String[] {"carol"});
        assertThat(carol.messages()).hasText(new String[] {"carol joined the room"});
    }

    @Test
    @DisplayName("Empty messages are not sent")
    void emptyMessageIsIgnored() {
        String room = uniqueRoom();
        ChatPage alice = newUser("/index.html").join(room, "alice");
        ChatPage bob = newUser("/index.html").join(room, "bob");
        assertThat(alice.messages().last()).hasText("bob joined the room");

        alice.send("   ");
        alice.send("after the blank one");

        assertThat(bob.messages().last()).hasText("alice: after the blank one");
        assertThat(bob.messages()).hasCount(2);
    }

    @Test
    @DisplayName("Leaving removes the user for everyone else")
    void leavingRoom() {
        String room = uniqueRoom();
        ChatPage alice = newUser("/index.html").join(room, "alice");
        ChatPage bob = newUser("/index.html").join(room, "bob");
        assertThat(alice.onlineUsers()).hasCount(2);

        bob.leave(true);

        assertThat(bob.joinForm()).isVisible();
        assertThat(alice.messages().last()).hasText("bob left the room");
        assertThat(alice.onlineUsers()).hasText(new String[] {"alice"});
    }

    @Test
    @DisplayName("Cancelling the leave confirmation keeps the user in the room")
    void cancelLeave() {
        String room = uniqueRoom();
        ChatPage alice = newUser("/index.html").join(room, "alice");

        alice.leave(false);

        assertThat(alice.chatRoom()).isVisible();
        assertThat(alice.roomTitle()).hasText("Room: " + room);
    }
}
