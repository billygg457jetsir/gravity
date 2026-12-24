package com.gravity.skill;

import com.gravity.ModContent;
import com.gravity.config.GravityConfig;
import com.gravity.data.PlayerData;
import com.gravity.net.Net;
import com.gravity.physics.GravityPhysics;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SkillManager {
    public static final class State {
        public float energy = GravityConfig.INSTANCE.maxEnergy;
        public final int[] readyAt = new int[5];
        public int combo, lastHit = -1000, castingUntil, stunnedUntil;
    }

    private static final Map<UUID, State> states = new HashMap<>();

    public static State state(ServerPlayerEntity p) {
        return states.computeIfAbsent(p.getUuid(), u -> new State());
    }

    public static void clear() {
        states.clear();
    }

    public static GravityConfig.Skill config(int i) {
        GravityConfig c = GravityConfig.INSTANCE;
        return switch (i) {
            case 0 -> c.crush;
            case 1 -> c.repel;
            case 2 -> c.blackHole;
            case 3 -> c.meteor;
            default -> c.shift;
        };
    }

    public static void stun(LivingEntity e, int ticks) {
        if (e instanceof ServerPlayerEntity p) state(p).stunnedUntil = p.server.getTicks() + ticks;
    }

    private static boolean canAct(ServerPlayerEntity p, State s, int now) {
        return p.isAlive() && !p.isSpectator() && !p.isSleeping() && now >= s.stunnedUntil && PlayerData.has(p);
    }

    public static void cast(ServerPlayerEntity p, int i) {
        if (i < 0 || i > 4) return;
        State s = state(p);
        int now = p.server.getTicks();
        // Gói tin gửi liên tục bị loại ở đây: đang thi triển hoặc đang hồi chiêu.
        if (!canAct(p, s, now) || now < s.castingUntil || now < s.readyAt[i]) return;
        GravityConfig.Skill c = config(i);
        if (s.energy < c.cost) {
            p.sendMessage(Text.translatable("msg.gravity.no_energy"), true);
            return;
        }
        s.energy -= c.cost;
        s.readyAt[i] = now + c.cooldown;
        s.castingUntil = now + 10;
        Net.anim(p, i);
        switch (i) {
            case 0 -> Skills.crush(p, c);
            case 1 -> Skills.repel(p, c);
            case 2 -> Skills.blackHole(p, c);
            case 3 -> Skills.meteor(p, c);
            default -> Skills.shift(p, c);
        }
        Net.sync(p);
    }

    /** Combo 5 đòn. */
    public static void combo(ServerPlayerEntity p, LivingEntity target) {
        State s = state(p);
        GravityConfig.Skill c = GravityConfig.INSTANCE.combo;
        int now = p.server.getTicks();
        if (!canAct(p, s, now) || now - s.lastHit < c.cooldown) return;
        if (!GravityPhysics.canAffect(p, target) || p.squaredDistanceTo(target) > c.range * c.range || !p.canSee(target)) return;
        if (now - s.lastHit > c.duration) s.combo = 0;
        s.combo = s.combo % 5 + 1;
        s.lastHit = now;
        boolean finisher = s.combo == 5;

        ServerWorld w = p.getServerWorld();
        target.damage(w.getDamageSources().playerAttack(p), finisher ? c.damage * 2.5f : c.damage + s.combo * 0.5f);
        Vec3d at = target.getPos().add(0, target.getHeight() * 0.6, 0);
        if (finisher) {
            GravityPhysics.push(target, p.getPos(), c.knockback * 4);
            Vfx.burst(w, ModContent.BLAST, at, 30, 0.3);
            Vfx.ring(w, ModContent.SHOCKWAVE, at, 0.5, 24, 0.5);
        } else {
            GravityPhysics.push(target, p.getPos(), c.knockback);
            Vfx.burst(w, ModContent.ENERGY, at, 6 + s.combo * 3, 0.1 + s.combo * 0.02);
        }
        Vfx.sound(w, at, ModContent.S_HIT, 1f, finisher ? 0.6f : 0.85f + s.combo * 0.08f);
        Net.anim(p, finisher ? 9 : 5 + (s.combo - 1) % 4);
        Net.sync(p);
    }

    public static void tick(MinecraftServer server) {
        int now = server.getTicks();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            State s = state(p);
            GravityConfig cfg = GravityConfig.INSTANCE;
            s.energy = Math.min(cfg.maxEnergy, s.energy + cfg.energyPerSecond / 20f);
            if (now % 5 == 0) Net.sync(p);
        }
    }
}
