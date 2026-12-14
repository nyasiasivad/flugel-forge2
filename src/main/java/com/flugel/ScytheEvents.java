package com.flugel;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Keeps exactly one scythe per owner:
 *  - /flugel recall (the Summon Scythe key) makes any scythe you dropped fade away and puts a fresh one in your hand.
 *  - On death the scythe is taken off your body (it never drops) and comes back to you when you respawn.
 */
@Mod.EventBusSubscriber(modid = FlugelMod.MOD_ID)
public class ScytheEvents {

    public static final String OWNER_KEY = "FlugelOwner";
    private static final String PENDING_KEY = "FlugelScythePending";

    // ------------------------------------------------------------------ helpers

    private static boolean isOwnedScythe(ItemStack stack, UUID owner) {
        if (!stack.is(FlugelMod.SCYTHE.get())) return false;
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(OWNER_KEY) && tag.getUUID(OWNER_KEY).equals(owner);
    }

    private static boolean carriesScythe(ServerPlayer player) {
        UUID id = player.getUUID();
        List<ItemStack> all = new ArrayList<>();
        all.addAll(player.getInventory().items);
        all.addAll(player.getInventory().armor);
        all.addAll(player.getInventory().offhand);
        for (ItemStack s : all) {
            if (s.is(FlugelMod.SCYTHE.get())) {
                CompoundTag tag = s.getOrCreateTag();
                if (!tag.hasUUID(OWNER_KEY)) tag.putUUID(OWNER_KEY, id);
                if (tag.getUUID(OWNER_KEY).equals(id)) return true;
            }
        }
        return false;
    }

    private static CompoundTag persisted(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, 10)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Make every scythe you left lying around fade away, then hand you a fresh one if you don't hold it. */
    public static void recall(ServerPlayer player) {
        UUID id = player.getUUID();
        MinecraftServer server = player.getServer();
        if (server == null) return;

        // 1) fade away every dropped scythe that belongs to this player
        for (ServerLevel level : server.getAllLevels()) {
            List<? extends ItemEntity> dropped = level.getEntities(
                    EntityTypeTest.forClass(ItemEntity.class), e -> isOwnedScythe(e.getItem(), id));
            for (ItemEntity item : new ArrayList<>(dropped)) {
                level.sendParticles(ParticleTypes.END_ROD, item.getX(), item.getY() + 0.3, item.getZ(), 25, 0.2, 0.3, 0.2, 0.05);
                level.sendParticles(ParticleTypes.SOUL, item.getX(), item.getY() + 0.3, item.getZ(), 10, 0.2, 0.3, 0.2, 0.03);
                level.playSound(null, item.getX(), item.getY(), item.getZ(),
                        SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0f, 1.2f);
                item.discard();
            }
        }

        // 2) bring a new one back to you (only if you aren't already carrying it)
        if (carriesScythe(player)) {
            player.displayClientMessage(Component.literal("Your scythe is already with you."), true);
            return;
        }
        ItemStack stack = new ItemStack(FlugelMod.SCYTHE.get());
        stack.getOrCreateTag().putUUID(OWNER_KEY, id);
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        } else if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        ServerLevel here = player.serverLevel();
        here.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 30, 0.4, 0.5, 0.4, 0.08);
        here.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.2, player.getZ(), 15, 0.4, 0.5, 0.4, 0.03);
        here.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.0f);
        player.displayClientMessage(Component.literal("Your scythe returns to you."), true);
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("flugel")
                .then(Commands.literal("recall").executes(ctx -> {
                    recall(ctx.getSource().getPlayerOrException());
                    return 1;
                })));
    }

    /** Taking the scythe off your dead body: it never drops, and a flag makes it return on respawn. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean hadScythe = event.getDrops().removeIf(drop -> drop.getItem().is(FlugelMod.SCYTHE.get()));
        if (hadScythe || player.hasEffect(FlugelMod.WINGED.get())) {
            persisted(player).putBoolean(PENDING_KEY, true);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = persisted(player);
        if (data.getBoolean(PENDING_KEY)) {
            data.remove(PENDING_KEY);
            recall(player);
        }
    }
}
