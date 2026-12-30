package pocket;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import java.util.LinkedHashSet;
import java.util.Set;

/** One transfer, built on the thread doing the work. Never retain live inventories. */
final class Feedback {
    final Set<BlockPos> targets = new LinkedHashSet<>();
    private final boolean remote;
    private int barrels;
    int moved, left;
    private String reason = "";

    Feedback(boolean remote) { this.remote = remote; }

    Feedback reason(String message) {
        reason = message;
        return this;
    }

    void add(BlockPos pos, boolean barrel, int count) {
        if (count <= 0) return;
        moved += count;
        if (targets.add(pos.immutable()) && barrel) barrels++;
    }

    String text(boolean detailed) {
        if (moved == 0) {
            if (left > 0) return detailed ? "Matching storage full • " + left + " left" : "Storage full";
            // Minimal drops optional hints, never a correction or partial result.
            int hint = reason.indexOf(" • ");
            if (!detailed && hint > 0 && !reason.startsWith("Inventory corrected")
                    && !reason.startsWith("Stack stopped")) return reason.substring(0, hint);
            return reason;
        }
        String result = (remote ? "Sent " : "Stored ") + moved + (moved == 1 ? " item" : " items");
        if (detailed) {
            int n = targets.size();
            String type = barrels == 0 ? (n == 1 ? "chest" : "chests")
                    : barrels == n ? (n == 1 ? "barrel" : "barrels") : "containers";
            result += " • " + n + " " + type;
        }
        if (left > 0) result += detailed ? " • " + left + " left (full)" : " • Storage full";
        else if (!reason.isEmpty()) result += " • " + reason;
        return result;
    }

    // Only the client touches the following state. Defer sparks while inventory covers the world.
    private static final java.util.ArrayDeque<BlockPos> sparks = new java.util.ArrayDeque<>();
    private static Object world;
    private static int lifetime;
    private static long lastSound;

    static void clear() {
        world = null;
        sparks.clear();
        lifetime = 0;
    }

    // UI playback works from Mod Menu before joining a world as well as in game.
    static void chime(Minecraft mc) {
        var prefs = Pocket.prefs();
        if (!prefs.feedback || !prefs.sound || prefs.volume <= 0) return;
        mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.core.Holder.direct(SoundEvents.AMETHYST_BLOCK_CHIME), 1.08F, prefs.volume / 100.0F));
    }

    void show(Minecraft mc) {
        var prefs = Pocket.prefs();
        clear();
        if (!prefs.feedback || mc.player == null) return;
        Pocket.message(text(prefs.detailed));
        if (moved == 0 || !reason.isEmpty()) return;
        long now = System.nanoTime();
        if (prefs.sound && prefs.volume > 0 && (lastSound == 0 || now - lastSound >= 250_000_000L)) {
            chime(mc);
            lastSound = now;
        }
        if (prefs.highlights) {
            world = mc.level;
            lifetime = 200;
            for (var pos : targets) {
                if (sparks.size() >= 32) break;
                sparks.add(pos);
            }
        }
    }

    static void tick(Minecraft mc) {
        Exclusions.tick(mc);
        if (sparks.isEmpty()) return;
        if (mc.level == null || mc.level != world || --lifetime <= 0
                || !Pocket.prefs().feedback || !Pocket.prefs().highlights) {
            clear();
            return;
        }
        if (mc.gui.screen() != null) return;
        for (int i = 0; i < 4 && !sparks.isEmpty(); i++) {
            var pos = sparks.removeFirst();
            if (!mc.level.hasChunkAt(pos)) continue;
            var state = mc.level.getBlockState(pos);
            if (!Deposit.supported(state)) continue;
            double x = pos.getX()+0.5, z = pos.getZ()+0.5;
            if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                var facing = ChestBlock.getConnectedDirection(state);
                x += facing.getStepX()*0.5;
                z += facing.getStepZ()*0.5;
            }
            for (int j = 0; j < 4; j++) {
                mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, x + (j == 0 ? -0.31 : j == 1 ? 0.31 : 0),
                        pos.getY()+1.06, z + (j == 2 ? -0.31 : j == 3 ? 0.31 : 0), 0, 0.025, 0);
            }
        }
        if (sparks.isEmpty()) clear();
    }
}
