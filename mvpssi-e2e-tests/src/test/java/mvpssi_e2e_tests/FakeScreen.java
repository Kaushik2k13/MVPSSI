package mvpssi_e2e_tests;

/**
 * Browsers cannot show the "choose what to share" dialog to an automated test, so every test page
 * gets this script before the app loads. It replaces navigator.mediaDevices.getDisplayMedia with a
 * fake screen: an animated canvas with a red background and a moving blue square. Viewers can then
 * be checked for red pixels to prove they really receive the sharer's screen.
 */
enum FakeScreen {
    /** The user picks a screen and allows sharing (video only, like most whole-screen shares). */
    ALLOW,
    /** The user shares a screen together with its audio. */
    ALLOW_WITH_AUDIO,
    /** The user cancels the dialog or blocks permission. */
    DENY;

    String initScript() {
        return """
                (() => {
                  const mode = '%s';
                  if (!navigator.mediaDevices) return;
                  navigator.mediaDevices.getDisplayMedia = async () => {
                    if (mode === 'DENY') {
                      throw new DOMException('Permission denied', 'NotAllowedError');
                    }
                    const canvas = document.createElement('canvas');
                    canvas.width = 640;
                    canvas.height = 360;
                    const ctx = canvas.getContext('2d');
                    let x = 0;
                    const draw = () => {
                      ctx.fillStyle = 'rgb(255, 0, 0)';
                      ctx.fillRect(0, 0, canvas.width, canvas.height);
                      ctx.fillStyle = 'rgb(0, 0, 255)';
                      ctx.fillRect(x, 140, 80, 80);
                      x = (x + 8) %% (canvas.width - 80);
                    };
                    draw();
                    setInterval(draw, 50);
                    const stream = canvas.captureStream(20);
                    if (mode === 'ALLOW_WITH_AUDIO') {
                      const audio = new AudioContext();
                      const tone = audio.createOscillator();
                      const output = audio.createMediaStreamDestination();
                      tone.connect(output);
                      tone.start();
                      audio.resume();
                      stream.addTrack(output.stream.getAudioTracks()[0]);
                    }
                    window.__fakeScreen = stream;
                    return stream;
                  };
                })();
                """.formatted(name());
    }
}
