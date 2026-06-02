package pl.jastk.watcher.core;

import net.minecraft.util.RandomSource;

public final class WatcherMessages {
    private static final String[] HUNT = {
            "Polowanie sie zaczyna.",
            "Masz 30 sekund.",
            "On nie odpusci.",
            "Biegnij albo patrz.",
            "Czas ucieka.",
            "Slyszysz jego kroki?",
            "Nie zatrzymuj sie.",
            "Jest wszedzie.",
            "To juz sie zaczelo."
    };

    private WatcherMessages() {
    }

    public static WatcherDirective randomDirective(RandomSource random) {
        WatcherDirective[] values = WatcherDirective.values();
        return values[random.nextInt(values.length)];
    }

    public static String textForDirective(WatcherDirective directive) {
        return directive.text();
    }

    public static String randomHerobrineFlavor(RandomSource random) {
        String[] lines = {
                "footsteps in the fog",
                "a whisper behind you",
                "the music suddenly stops",
                "a broken laugh in distance",
                "glitch in the dark",
                "run"
        };
        return lines[random.nextInt(lines.length)];
    }

    public static String randomHunt(RandomSource random) {
        return HUNT[random.nextInt(HUNT.length)];
    }
}
