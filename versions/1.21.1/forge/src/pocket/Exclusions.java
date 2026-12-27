package pocket;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.HashSet;
import java.util.Set;

/** Scoped by the same private world/player key as favorites, then by dimension and position. */
final class Exclusions {
    private static String profile;
    private static volatile Set<String> active = Set.of();

    static void bind(String key) {
        clearCues();
        profile = key;
        active = key == null ? Set.of() : Set.copyOf(Pocket.prefs().excluded.getOrDefault(key, Set.of()));
    }

    static BlockPos target() {
        var mc = Minecraft.getInstance();
        if (profile == null || mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) return null;
        var pos = hit.getBlockPos();
        return Deposit.supported(mc.level.getBlockState(pos)) ? pos.immutable() : null;
    }

    private static String key(Level level, BlockPos pos) {
        return level.dimension() + "|" + pos.asLong();
    }

    private static BlockPos partner(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                ? pos.relative(ChestBlock.getConnectedDirection(state)) : null;
    }

    static boolean contains(Level level, BlockPos pos) {
        var saved = active;
        if (saved.isEmpty()) return false;
        if (saved.contains(key(level, pos))) return true;
        var other = partner(level, pos);
        return other != null && saved.contains(key(level, other));
    }

    static void toggle(Level level, BlockPos pos) {
        if (profile == null || level == null || pos == null || !Deposit.supported(level.getBlockState(pos))) return;
        boolean remove = contains(level, pos);
        var next = new HashSet<>(active);
        var other = partner(level, pos);
        if (remove) {
            next.remove(key(level, pos));
            if (other != null) next.remove(key(level, other));
        } else {
            next.add(key(level, pos));
            if (other != null) next.add(key(level, other));
        }
        active = Set.copyOf(next);
        var prefs = Pocket.prefs();
        if (next.isEmpty()) prefs.excluded.remove(profile);
        else prefs.excluded.put(profile, next);
        prefs.save();
        clearCues();
        if (prefs.feedback && prefs.outlines) {
            pulse = pos.immutable();
            pulseLevel = level;
            included = remove;
            ticks = 60;
        }
    }

    // Only the most recent toggle animates. Never query the world for a list of
    // chests. Aim uses the existing crosshair hit and the saved set.
    private static BlockPos pulse, aimed;
    private static Level pulseLevel;
    private static int ticks;
    private static boolean included;

    private static void clearCues() {
        pulse = aimed = null;
        pulseLevel = null;
        ticks = 0;
    }

    static void tick(Minecraft mc) {
        var prefs = Pocket.prefs();
        var level = mc.level;
        if (!prefs.feedback || level == null || mc.player == null || (pulseLevel != null && level != pulseLevel)) {
            clearCues();
            return;
        }
        if (!prefs.outlines) {
            pulse = null;
            pulseLevel = null;
        }
        aimed = null;
        if (mc.screen != null) return;
        if (pulse != null) {
            if (!level.hasChunkAt(pulse) || !Deposit.supported(level.getBlockState(pulse))
                    || contains(level,pulse) == included) {
                ticks = 0;
            } else if (ticks % 5 == 0) {
                trace(mc, pulse, included, ticks);
            }
            if (--ticks <= 0) {
                pulse = null;
                pulseLevel = null;
            }
        }
        // Keep the old preference key so an existing opt-out is respected.
        if (!prefs.active || !prefs.aimLabel || active.isEmpty() || Remote.busy()) return;
        var pos = target();
        if (pos != null && contains(level, pos)) aimed = pos;
    }

    static boolean aimIconVisible(Minecraft mc) {
        // Only the tick consults saved exclusions. Check the current hit again
        // at draw time so moving the camera removes the icon immediately.
        return aimed != null && mc.screen == null && mc.player != null && !mc.player.isSpectator()
                && mc.options.getCameraType().isFirstPerson()
                && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && aimed.equals(hit.getBlockPos());
    }

    // Trace one perimeter, including both halves. Vanilla dust naturally
    // respects depth and particle settings. Fade by shrinking and thinning.
    private static void trace(Minecraft mc, BlockPos pos, boolean green, int remaining) {
        var level = mc.level;
        var shape = level.getBlockState(pos).getShape(level, pos);
        if (shape.isEmpty()) return;
        var box = shape.bounds().move(pos);
        var other = partner(level,pos);
        if (other != null && level.hasChunkAt(other) && pos.equals(partner(level, other))) {
            var second = level.getBlockState(other).getShape(level,other);
            if (!second.isEmpty()) box = box.minmax(second.bounds().move(other));
        }
        box = box.inflate(0.025);
        float size = 0.28F + 0.30F * remaining / 60F;
        var dust = new net.minecraft.core.particles.DustParticleOptions(green ? new org.joml.Vector3f(0.29F,0.90F,0.46F) : new org.joml.Vector3f(1F,0.28F,0.28F), size);
        int steps = remaining > 40 ? 3 : remaining > 20 ? 2 : 1;
        for (int i=0; i<steps; i++) {
            double t = (i + (remaining / 5 % 3) / 3.0) / steps;
            double x = box.minX + (box.maxX-box.minX)*t;
            double y = box.minY + (box.maxY-box.minY)*t;
            double z = box.minZ + (box.maxZ-box.minZ)*t;
            for (int side=0; side<4; side++) {
                double a = (side & 1)==0 ? box.minX : box.maxX;
                double b = (side & 2)==0 ? box.minZ : box.maxZ;
                double h = (side & 2)==0 ? box.minY : box.maxY;
                level.addParticle(dust, x, (side & 1)==0 ? box.minY : box.maxY, b, 0,0,0);
                level.addParticle(dust, a, y, b, 0,0,0);
                level.addParticle(dust, a, h, z, 0,0,0);
            }
        }
    }
}
