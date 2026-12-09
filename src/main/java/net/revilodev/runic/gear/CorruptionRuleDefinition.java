package net.revilodev.runic.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Map;

public record CorruptionRuleDefinition(Map<String, Double> negativeChance,
                                       Map<String, Double> positiveChance,
                                       Map<String, List<String>> negativeAttributes,
                                       Map<String, List<String>> positiveAttributes) {
    public static final Codec<CorruptionRuleDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("negative_chance", Map.of())
                    .forGetter(CorruptionRuleDefinition::negativeChance),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("positive_chance", Map.of())
                    .forGetter(CorruptionRuleDefinition::positiveChance),
            Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("negative_attributes", Map.of())
                    .forGetter(CorruptionRuleDefinition::negativeAttributes),
            Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("positive_attributes", Map.of())
                    .forGetter(CorruptionRuleDefinition::positiveAttributes)
    ).apply(instance, CorruptionRuleDefinition::new));
}
