package pl.jastk.watcher.client.animation;

public enum WatcherAnimationState {
    IDLE(0),
    CHARGE(1),
    TELEPORT(2),
    HEAD_TILT(3);

    private final int id;

    WatcherAnimationState(int id) {
        this.id = id;
    }

    public int id() {
        return this.id;
    }

    public static WatcherAnimationState fromId(int id) {
        for (WatcherAnimationState state : values()) {
            if (state.id == id) {
                return state;
            }
        }
        return IDLE;
    }
}
