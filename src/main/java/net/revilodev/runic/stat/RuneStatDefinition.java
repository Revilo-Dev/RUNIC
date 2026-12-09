package net.revilodev.runic.stat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record RuneStatDefinition(float min, float max, float etchingMin, float etchingMax,
                                 float cap, boolean percentBased, float rollStep, boolean enabled) {
    public static final Codec<RuneStatDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.optionalFieldOf("min", 0.0F).forGetter(RuneStatDefinition::min),
            Codec.FLOAT.optionalFieldOf("max", 0.0F).forGetter(RuneStatDefinition::max),
            Codec.FLOAT.optionalFieldOf("etching_min", 0.0F).forGetter(RuneStatDefinition::etchingMin),
            Codec.FLOAT.optionalFieldOf("etching_max", 0.0F).forGetter(RuneStatDefinition::etchingMax),
            Codec.FLOAT.optionalFieldOf("cap", 0.0F).forGetter(RuneStatDefinition::cap),
            Codec.BOOL.optionalFieldOf("percent_based", true).forGetter(RuneStatDefinition::percentBased),
            Codec.FLOAT.optionalFieldOf("roll_step", 1.0F).forGetter(RuneStatDefinition::rollStep),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(RuneStatDefinition::enabled)
    ).apply(instance, RuneStatDefinition::new));

    public RuneStatDefinition {
        max = Math.max(min, max);
        etchingMax = Math.max(etchingMin, etchingMax);
        rollStep = Math.max(0.1F, rollStep);
    }
}
