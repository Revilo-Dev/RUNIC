package net.revilodev.runic.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

public record RunicState(int version, int corruption, int synergyPotential,
                         List<ResourceLocation> synergies, boolean relicSocket,
                         Optional<ResourceLocation> relic, List<ResourceLocation> mythicRunes) {
    public static final int CURRENT_VERSION = 1;
    public static final RunicState EMPTY = new RunicState(CURRENT_VERSION, 0, 0, List.of(), false, Optional.empty(), List.of());
    public static final Codec<RunicState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("version", CURRENT_VERSION).forGetter(RunicState::version),
            Codec.INT.optionalFieldOf("corruption", 0).forGetter(RunicState::corruption),
            Codec.INT.optionalFieldOf("synergy_potential", 0).forGetter(RunicState::synergyPotential),
            ResourceLocation.CODEC.listOf().optionalFieldOf("synergies", List.of()).forGetter(RunicState::synergies),
            Codec.BOOL.optionalFieldOf("relic_socket", false).forGetter(RunicState::relicSocket),
            ResourceLocation.CODEC.optionalFieldOf("relic").forGetter(RunicState::relic),
            ResourceLocation.CODEC.listOf().optionalFieldOf("mythic_runes", List.of()).forGetter(RunicState::mythicRunes)
    ).apply(instance, RunicState::new));

    public RunicState {
        version = Math.max(1, version);
        corruption = Math.max(0, corruption);
        synergyPotential = Math.max(0, synergyPotential);
        synergies = List.copyOf(synergies == null ? List.of() : synergies);
        relic = relic == null ? Optional.empty() : relic;
        mythicRunes = List.copyOf(mythicRunes == null ? List.of() : mythicRunes);
    }

    public RunicState withCorruption(int value) {
        return new RunicState(version, Math.max(0, value), synergyPotential, synergies, relicSocket, relic, mythicRunes);
    }

    public RunicState withSynergyPotential(int value) {
        return new RunicState(version, corruption, Math.max(0, value), synergies, relicSocket, relic, mythicRunes);
    }

    public RunicState withSynergies(List<ResourceLocation> value) {
        return new RunicState(version, corruption, synergyPotential, value, relicSocket, relic, mythicRunes);
    }

    public RunicState withRelic(boolean socket, Optional<ResourceLocation> value) {
        return new RunicState(version, corruption, synergyPotential, synergies, socket, value, mythicRunes);
    }

    public RunicState withMythicRunes(List<ResourceLocation> value) {
        return new RunicState(version, corruption, synergyPotential, synergies, relicSocket, relic, value);
    }
}
