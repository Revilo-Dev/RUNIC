package net.revilodev.runic.compat;

import net.revilodev.runic.stat.RuneStatType;
import net.revilodev.runic.stat.RuneStatDefinitions;

public final class RunicCompat {
    private RunicCompat() {}

    public static boolean isStatAvailable(RuneStatType stat) {
        return RuneStatDefinitions.isAvailable(stat);
    }
}
