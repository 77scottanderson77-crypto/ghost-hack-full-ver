package ghost;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.entity.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.ChunkPos;

public final class Modules {
    public static final List<Module> ALL = List.of(
        new KillAura(), new Criticals(), new AutoTotem(), new AutoLog(),
        new BaseFinder(), new PlayerRadar(), new Fullbright(), new AutoSprint());

    static class KillAura extends Module {
        KillAura() { super("KillAura", "Combat"); }
        @Override public void tick() {
            if (mc.currentScreen != null || mc.player.isUsingItem()
                    || mc.player.getAttackCooldownProgress(0.5f) < 1f) return;
            LivingEntity best = null;
            double dist = 3.0 * 3.0;
            for (Entity e : mc.world.getEntities()) {
                if (!(e instanceof PlayerEntity || e instanceof HostileEntity) || e == mc.player) continue;
                LivingEntity l = (LivingEntity) e;
                double d = mc.player.squaredDistanceTo(l);
                if (l.isAlive() && d <= dist && mc.player.canSee(l)) { best = l; dist = d; }
            }
            if (best == null) return;
            for (Module m : ALL) if (m instanceof Criticals c && c.enabled) c.hop();
            mc.interactionManager.attackEntity(mc.player, best);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
    }

    // Works with KillAura. Good anticheats will flag it.
    static class Criticals extends Module {
        Criticals() { super("Criticals", "Combat"); }
        void hop() {
            var p = mc.player;
            if (!p.isOnGround() || p.isTouchingWater() || p.isInLava()) return;
            for (double off : new double[] {0.0625, 0})
                mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                    p.getX(), p.getY() + off, p.getZ(), false, p.horizontalCollision));
        }
    }

    static class AutoTotem extends Module {
        AutoTotem() { super("AutoTotem", "Combat"); }
        @Override public void tick() {
            var p = mc.player;
            if (mc.currentScreen != null || p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
            for (int i = 0; i < 36; i++) {
                if (!p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId,
                    i < 9 ? 36 + i : i, 40, SlotActionType.SWAP, p);
                return;
            }
        }
    }

    static class AutoLog extends Module {
        AutoLog() { super("AutoLog", "Combat"); }
        @Override public void tick() {
            if (mc.player.getHealth() > 8f || mc.player.isCreative()) return;
            enabled = false;
            mc.getNetworkHandler().getConnection().disconnect(Text.literal("Ghost AutoLog: low health"));
        }
    }

    static class BaseFinder extends Module {
        private final Set<String> seen = new HashSet<>();
        private int timer;
        BaseFinder() { super("BaseFinder", "Base"); }
        @Override public void tick() {
            if (++timer % 40 != 0) return;
            int r = mc.options.getClampedViewDistance();
            ChunkPos c = mc.player.getChunkPos();
            var server = mc.getCurrentServerEntry();
            String where = (server == null ? "singleplayer" : server.address) + " "
                + mc.world.getRegistryKey().getValue();
            for (int x = c.x - r; x <= c.x + r; x++)
                for (int z = c.z - r; z <= c.z + r; z++) {
                    var chunk = mc.world.getChunkManager().getWorldChunk(x, z);
                    if (chunk == null) continue;
                    int score = 0, shulkers = 0, chests = 0;
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be instanceof ShulkerBoxBlockEntity) { score += 6; shulkers++; }
                        else if (be instanceof EnderChestBlockEntity) score += 4;
                        else if (be instanceof HopperBlockEntity) score += 2;
                        else if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) { score++; chests++; }
                    }
                    if (score < 12 || !seen.add(where + x + "," + z)) continue;
                    String hit = "Stash at X " + (x * 16 + 8) + " Z " + (z * 16 + 8)
                        + " (" + shulkers + " shulkers, " + chests + " chests/barrels)";
                    msg("§a" + hit);
                    try {
                        Files.writeString(FabricLoader.getInstance().getGameDir().resolve("ghost-bases.txt"),
                            where + " | " + hit + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                    } catch (IOException e) { msg("§cCould not save: " + e.getMessage()); }
                }
        }
    }

    static class PlayerRadar extends Module {
        private final Set<UUID> near = new HashSet<>();
        PlayerRadar() { super("PlayerRadar", "Base"); }
        @Override public void tick() {
            Set<UUID> now = new HashSet<>();
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                now.add(p.getUuid());
                if (!near.contains(p.getUuid()))
                    msg("§e" + p.getName().getString() + " at " + p.getBlockPos().toShortString());
            }
            near.clear();
            near.addAll(now);
        }
        @Override protected void onDisable() { near.clear(); }
    }

    static class Fullbright extends Module {
        Fullbright() { super("Fullbright", "Utility"); }
        @Override public void tick() {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false));
        }
        @Override protected void onDisable() { mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION); }
    }

    static class AutoSprint extends Module {
        AutoSprint() { super("AutoSprint", "Utility"); }
        @Override public void tick() {
            if (mc.options.forwardKey.isPressed() && !mc.player.isSneaking()) mc.player.setSprinting(true);
        }
    }
}
