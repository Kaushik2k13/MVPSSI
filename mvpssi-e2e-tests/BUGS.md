# Bugs found by the E2E tests

Each bug has a test in `KnownBugsTest` that describes the correct behaviour and fails until the bug
is fixed. Run them with `mvn test -Pknown-bugs`. When a bug is fixed, move its test into the normal
suite.

## Screen sharing

### BUG-1: WebRTC share never reaches viewers already in the room (high)

- **Steps:** two users open the WebRTC page and join the same room; the first clicks **Share** and
  picks a screen.
- **Expected:** the second user gets "alice started WebRTC screen sharing" and sees the screen.
- **Actual:** the sharer gets the alert "Screen sharing failed: socket.to is not a function". The
  viewer gets no message and no video. The sharer's button still changes to **Stop Sharing**.
- **Note:** a user who joins *after* the share started does see the screen, because joining triggers
  a different code path (`user-joined`).
- **Cause:** `toggleScreenShare()` calls `socket.to(currentRoom).emit(...)`. `socket.to()` only exists
  on the server; in the browser it throws, so the share is never announced and peer connections are
  never created for existing users.
- **Suggested fix:** use `socket.emit('webrtc-share-started', { room: currentRoom, user: currentUser })`;
  the server already relays that event to the room.
- **Test:** `KnownBugsTest.webRtcShareReachesViewers`

### BUG-2: MSE share fails when the screen is shared without audio (high)

- **Steps:** on the MSE page, share a screen without audio (the normal case for a whole screen on
  most systems).
- **Expected:** the viewer sees the screen.
- **Actual:** the viewer's video stays empty. The browser reports "Initialization segment misses
  expected opus track", and every following chunk fails with `InvalidStateError`.
- **Note:** the same flow works when the share includes audio (tested in `ScreenShareTest`).
- **Cause:** the viewer always creates its `SourceBuffer` as `video/webm; codecs=vp8,opus`, and the
  sharer always records with that mime type, even when the stream has no audio track.
- **Suggested fix:** choose the mime type from the stream (`vp8` only when there is no audio track) and
  send it to viewers with the `start-screen-share` event.
- **Test:** `KnownBugsTest.mseShareWithoutAudio`

### BUG-3: MSE share is not shown to users who join during the share (medium)

- **Steps:** start an MSE share, then have a second user join the room.
- **Expected:** the new user sees the screen.
- **Actual:** the new user sees nothing.
- **Cause:** viewers only set up the MSE player on the `screen-share-started` event, which late joiners
  never get. They would also miss the WebM initialization segment, which is sent only in the first
  chunk.
- **Suggested fix:** tell new users about an active share when they join, and resend the initialization
  segment (or restart the recorder) for them.
- **Test:** `KnownBugsTest.mseLateJoiner`

### BUG-4: HLS streaming does not work at all (high)

- **Steps:** on the HLS page, the first user clicks **Stream**.
- **Expected:** the viewer's video plays the stream.
- **Actual:** the viewer gets "alice started HLS streaming" and then "HLS streaming error occurred".
  The playlist request returns 404.
- **Cause:** the HLS page never captures the screen, and the server has no route that produces
  `/hls/<room>/playlist.m3u8`. Only the start and stop events exist.
- **Suggested fix:** implement capture and server-side segmenting (for example with FFmpeg), or hide
  the HLS option until it exists.
- **Test:** `KnownBugsTest.hlsStreamPlays`

### BUG-5: Viewers keep seeing the screen after the sharer leaves (medium)

- **Steps:** start a share, then the sharer clicks **Leave** without stopping the share first.
- **Expected:** viewers get "alice left the room" and the shared screen disappears.
- **Actual:** the message arrives, but the last frame (canvas, MSE) or the video panel (WebRTC) stays
  on the viewer's screen. Reproduced on canvas, MSE and WebRTC.
- **Cause:** `leaveChat()` calls `socket.disconnect()` before `stopScreenShare()`, so the "stopped
  sharing" event is sent on a closed socket and never arrives. The `user-left` handler does not clear
  the screen.
- **Suggested fix:** stop the share before disconnecting, and clear the screen in the `user-left`
  handler when the user who left was sharing.
- **Tests:** `KnownBugsTest.sharerLeavesDuringShare`, `KnownBugsTest.sharerLeavesDuringShareWebRtc`

## Chat and rooms

### BUG-6: Chat messages are rendered as HTML (high)

- **Steps:** two users join the same room; one sends `<b id="injected">bold</b>`.
- **Expected:** the other user sees the text `<b id="injected">bold</b>`.
- **Actual:** the other user sees **bold**. The message was inserted into the page as HTML.
- **Impact:** any user can inject HTML, including script, into everyone else's page in the room
  (cross-site scripting). User names are inserted the same way.
- **Cause:** `addMessage()` builds the message with `innerHTML` from the user's name and message, on
  all four pages.
- **Suggested fix:** create the elements and set `textContent` instead of using `innerHTML`.
- **Test:** `KnownBugsTest.messagesAreNotRenderedAsHtml`

### BUG-7: "Quick Start with Canvas" opens the WebRTC page (low)

- **Steps:** open `/protocol-selector.html` and click **Quick Start with Canvas**.
- **Expected:** `/index.html` (canvas streaming) opens.
- **Actual:** `/index-webrtc.html` opens.
- **Cause:** the button calls `selectProtocol('webrtc')`.
- **Suggested fix:** call `selectProtocol('canvas')`, or rename the button.
- **Test:** `KnownBugsTest.quickStartOpensCanvas`

### BUG-8: A user cannot join a room again after leaving (medium)

- **Steps:** join a room, click **Leave** and confirm, then fill in the form and click **Join Room** again.
- **Expected:** the user is back in the room.
- **Actual:** nothing happens; the join form stays on screen.
- **Cause:** `leaveChat()` calls `socket.disconnect()` and the socket is never reconnected, so the
  `join-room` event is never sent.
- **Suggested fix:** emit a `leave-room` event instead of disconnecting, or call `socket.connect()`
  before joining.
- **Test:** `KnownBugsTest.rejoinAfterLeaving`

### BUG-9: Users with the same name disappear together (medium)

- **Steps:** an observer and two users named `sam` join the same room; one `sam` leaves.
- **Expected:** the observer still sees the other `sam` in the online list.
- **Actual:** the online list shows only `observer`, although one `sam` is still connected.
- **Cause:** the server stores room members by name in a `Set`, so two users with the same name are one
  entry, and the first one to leave removes it.
- **Suggested fix:** store members by socket id, or reject a name that is already taken in the room.
- **Test:** `KnownBugsTest.duplicateNamesOnLeave`
