package com.flugel;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The Flugel scythe: withers what it hits and heals you a little each hit. */
public class ScytheItem extends SwordItem {

    public ScytheItem(Tier tier, int attackDamage, float attackSpeed, Item.Properties properties) {
        super(tier, attackDamage, attackSpeed, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);

        if (attacker.level() instanceof ServerLevel level) {
            // Wither for 5 seconds, and steal 1 heart.
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0), attacker);
            attacker.heal(2.0f);

            double x = target.getX();
            double y = target.getY() + target.getBbHeight() / 2.0;
            double z = target.getZ();
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 24, 0.3, 0.4, 0.3, 0.06);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
            level.playSound(null, x, y, z, SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        return result;
    }

    /** Mark the scythe with its owner so it can be recalled and kept off dead bodies. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!level.isClientSide && entity instanceof Player player) {
            CompoundTag tag = stack.getOrCreateTag();
            if (!tag.hasUUID(ScytheEvents.OWNER_KEY)) {
                tag.putUUID(ScytheEvents.OWNER_KEY, player.getUUID());
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Withers what it hits"));
        tooltip.add(Component.literal("Steals a heart on every hit"));
    }
}
