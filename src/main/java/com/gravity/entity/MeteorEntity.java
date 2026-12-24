package com.gravity.entity;

import com.gravity.ModContent;
import com.gravity.config.GravityConfig;
import com.gravity.physics.GravityPhysics;
import com.gravity.skill.Vfx;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public class MeteorEntity extends Entity {
    private ServerPlayerEntity owner;

    public MeteorEntity(EntityType<? extends MeteorEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public void launch(ServerPlayerEntity owner, Vec3d from, Vec3d target) {
        this.owner = owner;
        refreshPositionAndAngles(from.x, from.y, from.z, 0, 0);
        setVelocity(target.subtract(from).normalize().multiply(1.3));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(getWorld() instanceof ServerWorld w)) return;
        if (owner == null || owner.isRemoved() || owner.getServerWorld() != w || age > 200) {
            discard();
            return;
        }
        Vec3d pos = getPos(), next = pos.add(getVelocity());
        HitResult block = w.raycast(new RaycastContext(pos, next,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, this));
        Box path = getBoundingBox().stretch(getVelocity()).expand(0.3);
        boolean entityHit = !w.getEntitiesByClass(LivingEntity.class, path,
                e -> GravityPhysics.canAffect(owner, e)).isEmpty();
        if (block.getType() != HitResult.Type.MISS) {
            impact(w, block.getPos());
        } else if (entityHit) {
            impact(w, next);
        } else {
            setPosition(next.x, next.y, next.z);
            Vec3d c = pos.add(0, 1.2, 0);
            Vfx.burst(w, ModContent.TRAIL, c, 8, 0.02);
            Vfx.burst(w, ModContent.ORB, c, 2, 0.05);
        }
    }

    private void impact(ServerWorld w, Vec3d at) {
        GravityConfig.Skill s = GravityConfig.INSTANCE.meteor;
        for (LivingEntity e : GravityPhysics.targets(w, owner, at, s.radius, s.maxTargets)) {
            float falloff = (float) Math.max(0.35, 1 - e.getPos().distanceTo(at) / s.radius);
            e.damage(w.getDamageSources().playerAttack(owner), s.damage * falloff);
            GravityPhysics.push(e, at, s.knockback);
        }
        Vec3d up = at.add(0, 0.5, 0);
        Vfx.burst(w, ModContent.BLAST, up, 80, 0.5);
        Vfx.burst(w, ModContent.ROCK, up, 60, 0.4);
        Vfx.ring(w, ModContent.SHOCKWAVE, up, 1, 48, 0.8);
        Vfx.ring(w, ModContent.WAVE, up.add(0, 1, 0), 2, 32, 0.45);
        Vfx.sound(w, at, ModContent.S_IMPACT, 4f, 1f);
        if (GravityConfig.INSTANCE.blockDestruction) crater(w, BlockPos.ofFloored(at), Math.min(6, s.radius * 0.6));
        discard();
    }

    private void crater(ServerWorld w, BlockPos center, double radius) {
        int r = (int) Math.ceil(radius), broken = 0;
        for (BlockPos p : BlockPos.iterate(center.add(-r, -r, -r), center.add(r, r, r))) {
            if (broken >= GravityConfig.INSTANCE.maxBlocks) return;
            if (p.getSquaredDistance(center) > radius * radius || !w.canPlayerModifyAt(owner, p)) continue;
            BlockState st = w.getBlockState(p);
            if (st.isAir() || st.hasBlockEntity() || st.getHardness(w, p) < 0 || protectedBlock(st)) continue;
            w.breakBlock(p, false, owner);
            broken++;
        }
    }

    private static boolean protectedBlock(BlockState s) {
        return s.isOf(Blocks.BEDROCK) || s.isOf(Blocks.END_PORTAL_FRAME) || s.isOf(Blocks.END_PORTAL)
                || s.isOf(Blocks.NETHER_PORTAL) || s.isOf(Blocks.OBSIDIAN) || s.isOf(Blocks.CRYING_OBSIDIAN)
                || s.isOf(Blocks.BARRIER) || s.isOf(Blocks.COMMAND_BLOCK) || s.isOf(Blocks.REINFORCED_DEEPSLATE);
    }

    @Override protected void initDataTracker() {}
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
    @Override public boolean shouldSave() { return false; }

    @Override
    public Packet<ClientPlayPacketListener> createSpawnPacket() {
        return new EntitySpawnS2CPacket(this);
    }
}
