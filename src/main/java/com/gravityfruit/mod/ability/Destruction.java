package com.gravityfruit.mod.ability;

import com.gravityfruit.mod.config.GravityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Real, permanent block breaking. Containers, unbreakable and very hard blocks are left alone. */
public final class Destruction {
    private static final float MAX_HARDNESS = 5.0f;

    /** A bowl shaped crater: everything above the centre within radius, and a shallow dip below. */
    public static void blast(ServerPlayer owner, Vec3 center, double radius) {
        if (!GravityConfig.TERRAIN.get()) return;
        ServerLevel level = owner.serverLevel();
        BlockPos middle = BlockPos.containing(center.x, center.y - 0.5, center.z);
        int r = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -r / 2, -r), middle.offset(r, r, r))) {
            double dx = pos.getX() - middle.getX();
            double dy = pos.getY() - middle.getY();
            double dz = pos.getZ() - middle.getZ();
            if (dy < 0) dy *= 2.5;
            if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
            smash(owner, level, pos);
        }
    }

    /** Breaks only what stands above the given height, so the floor under the caster stays. */
    public static void sweep(ServerPlayer owner, Vec3 feet, double radius) {
        if (!GravityConfig.TERRAIN.get()) return;
        ServerLevel level = owner.serverLevel();
        BlockPos middle = BlockPos.containing(feet.x, feet.y + 0.1, feet.z);
        int r = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, 0, -r), middle.offset(r, 4, r))) {
            double dx = pos.getX() - middle.getX();
            double dz = pos.getZ() - middle.getZ();
            if (dx * dx + dz * dz <= radius * radius) smash(owner, level, pos);
        }
    }

    private static void smash(ServerPlayer owner, ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()) return;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || hardness > MAX_HARDNESS || !level.mayInteract(owner, pos)) return;
        BlockPos fixed = pos.immutable();
        // Only some blocks show break particles and sound, to keep big blasts smooth.
        if (level.random.nextInt(8) == 0) level.destroyBlock(fixed, false, owner);
        else level.setBlock(fixed, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
    }

    private Destruction() {}
}
