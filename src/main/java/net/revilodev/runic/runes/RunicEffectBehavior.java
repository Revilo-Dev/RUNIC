package net.revilodev.runic.runes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record RunicEffectBehavior(float chanceMultiplier, float durationMultiplier, int amplifierBonus) {
    public static final RunicEffectBehavior DEFAULT = new RunicEffectBehavior(1.0F, 1.0F, 0);
    public static final Codec<RunicEffectBehavior> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.optionalFieldOf("chance_multiplier", 1.0F).forGetter(RunicEffectBehavior::chanceMultiplier),
            Codec.FLOAT.optionalFieldOf("duration_multiplier", 1.0F).forGetter(RunicEffectBehavior::durationMultiplier),
            Codec.INT.optionalFieldOf("amplifier_bonus", 0).forGetter(RunicEffectBehavior::amplifierBonus)
    ).apply(instance, RunicEffectBehavior::new));
}
