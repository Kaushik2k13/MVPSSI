package mvpssi_e2e_tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

class ProtocolSelectorTest extends BaseTest {

    private Page page;

    @BeforeEach
    void openSelector() {
        page = newUserPage();
        page.navigate(BASE_URL + "/protocol-selector.html");
    }

    @Test
    @DisplayName("Selector lists the four streaming protocols")
    void listsProtocols() {
        assertThat(page.locator(".protocol-card .protocol-title"))
                .hasText(new String[] {"Canvas Streaming", "MSE Protocol", "HLS Protocol", "WebRTC Protocol"});
    }

    @ParameterizedTest(name = "{0} opens {1}")
    @CsvSource({
            "Canvas Streaming, /index.html",
            "MSE Protocol,     /index-mse.html",
            "HLS Protocol,     /index-hls.html",
            "WebRTC Protocol,  /index-webrtc.html"
    })
    @DisplayName("Each protocol card opens its chat page")
    void cardOpensPage(String protocol, String path) {
        Locator card = page.locator(".protocol-card").filter(new Locator.FilterOptions().setHasText(protocol));
        card.click();

        assertThat(page).hasURL(BASE_URL + path);
        assertThat(page.locator("#joinBtn")).isVisible();
    }
}
