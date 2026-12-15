package net.revilodev.runic.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;


public class BleedingMobEffect extends MobEffect {
    public BleedingMobEffect() {
        super(MobEffectCategory.HARMFUL, 0x8B0000);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        float percentPerSecond = 0.05f;
        float damage = percentPerSecond * entity.getMaxHealth();
        entity.hurt(entity.damageSources().magic(), damage);
        level.sendParticles(
                net.minecraft.core.particles.ParticleTypes.DAMAGE_INDICATOR,
                entity.getX(),
                entity.getY() + entity.getBbHeight() * 0.6,
                entity.getZ(),
                6,
                0.3,
                0.25,
                0.3,
                0.1
        );
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplifier) {
        return tickCount % 20 == 0 && tickCount < 100;
    }

}
