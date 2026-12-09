package net.revilodev.runic.loot.rarity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;

public record EnhancementRarityDefinition(EnhancementRarity defaultRarity,
                                          Map<String, EnhancementRarity> entries,
                                          Map<EnhancementRarity, Integer> weights) {
    public static final Codec<EnhancementRarityDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            EnhancementRarity.CODEC.optionalFieldOf("default", EnhancementRarity.COMMON)
                    .forGetter(EnhancementRarityDefinition::defaultRarity),
            Codec.unboundedMap(Codec.STRING, EnhancementRarity.CODEC)
                    .optionalFieldOf("entries", Map.of())
                    .forGetter(EnhancementRarityDefinition::entries),
            Codec.unboundedMap(EnhancementRarity.CODEC, Codec.INT)
                    .optionalFieldOf("weights", Map.of())
                    .forGetter(EnhancementRarityDefinition::weights)
    ).apply(instance, EnhancementRarityDefinition::new));

    public EnhancementRarityDefinition {
        entries = Map.copyOf(entries);
        weights = Map.copyOf(weights);
    }
}
