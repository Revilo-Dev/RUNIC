package net.revilodev.runic.event;

import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.Event;
import net.revilodev.runic.stat.RuneStatType;

public final class RunicStatRollEvent extends Event {
    private final RuneStatType stat;
    private final boolean etching;
    private final RandomSource random;
    private float value;

    public RunicStatRollEvent(RuneStatType stat, float value, boolean etching, RandomSource random) {
        this.stat = stat;
        this.value = value;
        this.etching = etching;
        this.random = random;
    }

    public RuneStatType stat() { return stat; }
    public float value() { return value; }
    public void setValue(float value) { this.value = value; }
    public boolean etching() { return etching; }
    public RandomSource random() { return random; }
}
