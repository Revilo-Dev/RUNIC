package net.revilodev.runic.api;

import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunicCodecTest {
    @Test
    void upgradeCodecRoundTripsNamespacedPayload() {
        RunicUpgrade input = new RunicUpgrade(
                Identifier.fromNamespaceAndPath("example", "stat"),
                Optional.of(Identifier.fromNamespaceAndPath("runic", "power")),
                4.5F,
                2);
        var encoded = RunicUpgrade.CODEC.encodeStart(JsonOps.INSTANCE, input).result().orElseThrow();
        RunicUpgrade decoded = RunicUpgrade.CODEC.parse(JsonOps.INSTANCE, encoded).result().orElseThrow();
        assertEquals(input, decoded);
    }

    @Test
    void malformedUpgradeIsRejectedByCodec() {
        var result = RunicUpgrade.CODEC.parse(JsonOps.INSTANCE,
                JsonOps.INSTANCE.emptyMap());
        assertTrue(result.isError());
    }
}
