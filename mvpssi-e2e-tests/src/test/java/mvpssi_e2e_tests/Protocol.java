package mvpssi_e2e_tests;

/** What differs between the four streaming pages: URL, viewer element, button labels and messages. */
enum Protocol {
    CANVAS("/index.html", "#screenShare", "Stop Sharing", "Share Screen",
            "started sharing their screen", "stopped sharing their screen"),
    MSE("/index-mse.html", "#screenShare", "Stop Sharing", "Share Screen",
            "started sharing their screen", "stopped sharing their screen"),
    HLS("/index-hls.html", "#hlsVideo", "Stop Stream", "Stream",
            "started HLS streaming", "stopped HLS streaming"),
    WEBRTC("/index-webrtc.html", "#webrtcVideo", "Stop Sharing", "Share Screen",
            "started WebRTC screen sharing", "stopped WebRTC screen sharing");

    final String path;
    final String viewerSelector;
    final String stopLabel;
    final String shareLabelAfterStop;
    final String startedMessage;
    final String stoppedMessage;

    Protocol(String path, String viewerSelector, String stopLabel, String shareLabelAfterStop,
             String startedMessage, String stoppedMessage) {
        this.path = path;
        this.viewerSelector = viewerSelector;
        this.stopLabel = stopLabel;
        this.shareLabelAfterStop = shareLabelAfterStop;
        this.startedMessage = startedMessage;
        this.stoppedMessage = stoppedMessage;
    }
}
