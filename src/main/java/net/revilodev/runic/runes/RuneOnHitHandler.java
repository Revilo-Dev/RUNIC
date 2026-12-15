package net.revilodev.runic.runes;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.revilodev.runic.RunicMod;
import net.neoforged.neoforge.common.NeoForge;
import net.revilodev.runic.event.RunicEffectCalculationEvent;
import net.revilodev.runic.stat.RuneStatType;
import net.revilodev.runic.stat.RuneStats;
import net.revilodev.runic.synergy.SynergyEffects;

@EventBusSubscriber(modid = RunicMod.MOD_ID)
public final class RuneOnHitHandler {

    private static final Identifier BLEEDING_ID =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "bleeding");
    private static final Identifier STUN_ID =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "stunning");
    private static final Identifier SHOCK_ID =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "shocking");

    private RuneOnHitHandler() {}

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;
        if (player.level().isClientSide()) return;

        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty()) return;

        RuneStats stats = RuneStats.get(weapon);

        RandomSource rand = player.getRandom();

        if (stats != null && !stats.isEmpty()) {
            tryRollEffect(stats, RuneStatType.BLEEDING_CHANCE, BLEEDING_ID, weapon, target, rand,
                    () -> applyCustomEffectOrSkip(target, BLEEDING_ID, 100, 0, weapon));

            tryRollEffect(stats, RuneStatType.STUN_CHANCE, STUN_ID, weapon, target, rand,
                    () -> applyCustomEffectOrSkip(target, STUN_ID, 60, 0, weapon));

            tryRollEffect(stats, RuneStatType.SHOCKING_CHANCE, SHOCK_ID, weapon, target, rand,
                    () -> {
                        summonShockingLightning(player, target);
                        if (!applyCustomEffectOrSkip(target, SHOCK_ID, 80, 0, weapon)) {
                            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
                        }
                    });

            tryRollEffect(stats, RuneStatType.POISON_CHANCE, Identifier.withDefaultNamespace("poison"), weapon, target, rand,
                    () -> applyVanillaEffect(target, weapon, Identifier.withDefaultNamespace("poison"), 100, 0, MobEffects.POISON));

            tryRollEffect(stats, RuneStatType.WEAKENING_CHANCE, Identifier.withDefaultNamespace("weakness"), weapon, target, rand,
                    () -> applyVanillaEffect(target, weapon, Identifier.withDefaultNamespace("weakness"), 120, 0, MobEffects.WEAKNESS));

            tryRollEffect(stats, RuneStatType.FLAME_CHANCE, Identifier.withDefaultNamespace("flame"), weapon, target, rand,
                    () -> target.setRemainingFireTicks(80));

            tryRollEffect(stats, RuneStatType.WITHERING_CHANCE, Identifier.withDefaultNamespace("wither"), weapon, target, rand,
                    () -> applyVanillaEffect(target, weapon, Identifier.withDefaultNamespace("wither"), 100, 0, MobEffects.WITHER));

            tryRollEffect(stats, RuneStatType.FREEZING_CHANCE, Identifier.withDefaultNamespace("freezing"), weapon, target, rand,
                    () -> {
                        int level = stats.get(RuneStatType.FREEZING_CHANCE) <= RuneStatType.FREEZING_CHANCE.etchingMaxPercent() ? 1 : 2;
                        SynergyEffects.markFrozen(target, player, level);
                    });
        }

        SynergyEffects.onWeaponAttack(player, target, weapon, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    private static void tryRollEffect(RuneStats stats,
                                      RuneStatType type,
                                      Identifier effect,
                                      ItemStack source,
                                      LivingEntity target,
                                      RandomSource rand,
                                      Runnable onSuccess) {
        float pct = stats.get(type);
        if (pct <= 0.0F) return;
        RunicEffectBehavior behavior = RunicEffectEnchantmentData.behavior(effect);
        float chance = Math.max(0.0F, (pct / 100.0F) * behavior.chanceMultiplier());
        RunicEffectCalculationEvent event = new RunicEffectCalculationEvent(source, target, effect, chance, 0, 0);
        NeoForge.EVENT_BUS.post(event);
        if (rand.nextFloat() <= event.chance()) onSuccess.run();
    }


    private static boolean applyCustomEffectOrSkip(LivingEntity target,
                                                   Identifier id,
                                                   int duration,
                                                   int amplifier, ItemStack source) {

        RunicEffectBehavior behavior = RunicEffectEnchantmentData.behavior(id);
        int adjustedDuration = Math.max(0, Math.round(duration * behavior.durationMultiplier()));
        int adjustedAmplifier = Math.max(0, amplifier + behavior.amplifierBonus());
        RunicEffectCalculationEvent event = new RunicEffectCalculationEvent(source, target, id, 1.0F,
                adjustedDuration, adjustedAmplifier);
        NeoForge.EVENT_BUS.post(event);
        if (event.duration() <= 0) return false;

        ResourceKey<MobEffect> key = ResourceKey.create(Registries.MOB_EFFECT, id);
        var holderOpt = BuiltInRegistries.MOB_EFFECT.get(key);
        if (holderOpt.isEmpty()) {
            return false;
        }

        Holder<MobEffect> effect = holderOpt.get();

        target.addEffect(new MobEffectInstance(
                effect,
                event.duration(),
                event.amplifier(),
                false,
                false,
                true
        ));

        return true;
    }

    private static void applyVanillaEffect(LivingEntity target, ItemStack source, Identifier id,
                                           int duration, int amplifier, Holder<MobEffect> effect) {
        RunicEffectBehavior behavior = RunicEffectEnchantmentData.behavior(id);
        int adjustedDuration = Math.max(0, Math.round(duration * behavior.durationMultiplier()));
        int adjustedAmplifier = Math.max(0, amplifier + behavior.amplifierBonus());
        RunicEffectCalculationEvent event = new RunicEffectCalculationEvent(source, target, id, 1.0F,
                adjustedDuration, adjustedAmplifier);
        NeoForge.EVENT_BUS.post(event);
        if (event.duration() > 0) target.addEffect(new MobEffectInstance(effect, event.duration(), event.amplifier()));
    }

    private static void summonShockingLightning(Player player, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }

        net.minecraft.world.entity.Entity spawned = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("lightning_bolt"))
                .create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if (!(spawned instanceof LightningBolt lightning)) {
            return;
        }

        lightning.setPos(target.getX(), target.getY(), target.getZ());
        // visual only lightning
        lightning.setVisualOnly(true);
        if (player instanceof ServerPlayer serverPlayer) {
            lightning.setCause(serverPlayer);
        }

        level.addFreshEntity(lightning);
    }
}
