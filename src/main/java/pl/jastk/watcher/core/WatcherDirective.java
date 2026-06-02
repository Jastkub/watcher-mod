package pl.jastk.watcher.core;

public enum WatcherDirective {
    I_AM_BEHIND_YOU("I AM BEHIND YOU"),
    I_AM_WATCHING_YOU("I AM WATCHING YOU"),
    DO_NOT_TURN_AROUND("DO NOT TURN AROUND"),
    RUN("RUN"),
    I_SEE_YOU("I SEE YOU"),
    LOOK_AT_ME("LOOK AT ME");

    private final String text;

    WatcherDirective(String text) {
        this.text = text;
    }

    public String text() {
        return this.text;
    }
}
