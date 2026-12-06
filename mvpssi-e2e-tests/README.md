# MVPSSI E2E tests

End-to-end tests for MVPSSI, a screen-sharing chat-room app with four streaming protocols (canvas,
MSE, HLS and WebRTC). Written in Java with [Playwright for Java](https://playwright.dev/java/) and
JUnit, and run in GitHub Actions on every push and pull request.

## What is tested

| Area | Tests |
|------|-------|
| Screen sharing | start and stop a share; the viewer actually receives and displays the sharer's screen; the browser's own "Stop sharing" bar; denied screen permission; users who join during a share |
| Protocol workflows | each protocol card opens its page; joining and chatting work on all four protocol pages |
| Chat and rooms | real-time messages between users (Send button and Enter key); rooms are isolated; empty messages are not sent; leaving and cancelling the leave confirmation; join form validation |
| Known bugs | 11 tests that reproduce 9 open bugs, documented in [BUGS.md](BUGS.md) |

34 tests in the normal run, plus 11 known-bug tests.

## How screen sharing is tested

- **Fake screen**: browsers do not let automated tests click the "choose what to share" dialog, so
  `FakeScreen` replaces `getDisplayMedia` before the page loads. It returns an animated canvas (red
  background, moving blue square), with or without an audio track, or rejects with
  `NotAllowedError` to simulate a user who denies permission.
- **Checking what the viewer sees**: `ChatPage.waitForSharedScreen` draws the viewer's `<img>` or
  `<video>` onto a canvas and waits for the red background, so a test only passes when the sharer's
  screen has really arrived and is being displayed, not just when an element is visible.
- **Sharer and viewer side by side**: each user runs in their own isolated browser context with their
  own socket connection, so one test covers both ends of a share.
- **One table for all protocols**: `Protocol` holds what differs between the pages (URL, viewer
  element, button labels, messages), so the same test runs on several protocols.

## Other details

- **Starts the app itself**: `AppServer` starts `node server.js` before the tests and stops it
  afterwards. If the app is already running on port 3000, that instance is reused.
- **Page Object Model**: `ChatPage` wraps the UI that all four protocol pages share.
- **Browser dialogs**: alerts and the leave confirmation are handled with Playwright dialog handlers.
- **Isolation**: every test uses its own random room name.
- **Web-first assertions**: Playwright's `assertThat(...)` waits for the expected state, so there are no
  sleeps.
- **Debugging failures**: a Playwright trace for each user is saved to `target/traces/` when a test
  fails. In CI the traces and the server log are uploaded as a build artifact.

## Running locally

Requirements: Node.js, Java 21+ and Maven. Run `npm ci` in the repository root once.

```bash
cd mvpssi-e2e-tests
mvn test                      # normal suite, headless
mvn test -Dheadless=false     # watch the browsers
mvn test -Pknown-bugs         # run the known-bug tests (they fail until the bugs are fixed)
```

Open a saved trace with:

```bash
mvn exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.classpathScope=test -Dexec.args="show-trace target/traces/<file>.zip"
```
