package com.gravityfruit.mod.ability;

import com.gravityfruit.mod.entity.SkillEntity;
import com.gravityfruit.mod.entity.VortexEntity;
import com.gravityfruit.mod.entity.CataclysmEntity;
import com.gravityfruit.mod.capability.GravityDataProvider;
import com.gravityfruit.mod.capability.IGravityData;
import com.gravityfruit.mod.entity.GravityAuraEntity;
import com.gravityfruit.mod.entity.OrbitalBoulderEntity;
import com.gravityfruit.mod.network.ModNetwork;
import com.gravityfruit.mod.network.SyncGravityDataS2CPacket;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative input handling: validation, hold timing, channeling and flight. */
public final class AbilityManager {
    private static final int FLIGHT_HOLD = 5;

    private static final int PRISON_HOLD = 10;

    public static final class State {
        final Map<AbilityType, Long> pressedAt = new EnumMap<>(AbilityType.class);
        final SkillEntity[] skills = new SkillEntity[2];
        CataclysmEntity cataclysm;
        GravityAuraEntity flight;
        boolean flying;
        final List<OrbitalBoulderEntity> boulders = new ArrayList<>();
        final List<OrbitalBoulderEntity> shards = new ArrayList<>();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    private static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }

    public static boolean isFlying(ServerPlayer player) {
        return state(player).flying;
    }

    public static boolean isAuraActive(GravityAuraEntity aura) {
        for (State state : STATES.values()) {
            if (state.flight == aura) return true;
        }
        return false;
    }

    public static void sync(ServerPlayer player) {
        IGravityData data = GravityDataProvider.get(player);
        if (data == null) return;
        int[] cooldowns = new int[Cooldown.values().length];
        for (Cooldown cooldown : Cooldown.values()) {
            cooldowns[cooldown.ordinal()] = data.remaining(cooldown, now(player));
        }
        ModNetwork.send(player, new SyncGravityDataS2CPacket(data.hasGravityFruit(), data.forceMeter(),
                data.upgradeStage(), isFlying(player), cooldowns));
    }

    public static void grant(ServerPlayer player) {
        IGravityData data = GravityDataProvider.get(player);
        if (data == null) return;
        data.setGravityFruit(true);
        data.setUpgradeStage(3);
        player.displayClientMessage(Component.translatable("message.gravityfruit.gained"), false);
        Combat.sound(player.serverLevel(), player.position(), ModRegistry.BOOM.get(), 1.0f, 0.8f);
        sync(player);
    }

    public static void remove(ServerPlayer player) {
        IGravityData data = GravityDataProvider.get(player);
        if (data == null) return;
        cancel(player);
        data.setGravityFruit(false);
        data.setForceMeter(0);
        player.displayClientMessage(Component.translatable("message.gravityfruit.removed"), false);
        sync(player);
    }

    public static void gainMeter(ServerPlayer player, float amount) {
        // The video shows no rule for filling the Gravitational Force bar, so nothing charges it.
    }

    public static void handle(ServerPlayer player, AbilityType type, boolean pressed) {
        IGravityData data = GravityDataProvider.get(player);
        if (data == null || !data.hasGravityFruit() || !player.isAlive() || player.isSpectator()) return;
        if (inCinematic(player)) return;
        if (pressed && Stun.isStunned(player)) return;
        if (pressed) {
            press(player, data, type);
        } else {
            release(player, data, type);
        }
    }

    private static boolean unlocked(ServerPlayer player, IGravityData data, int stage) {
        if (data.upgradeStage() >= stage) return true;
        player.displayClientMessage(Component.translatable("message.gravityfruit.locked", stage), true);
        return false;
    }

    private static boolean freeHand(ServerPlayer player) {
        return player.getMainHandItem().isEmpty() || player.getMainHandItem().is(ModRegistry.GRAVITY_FRUIT.get());
    }

    private static void cast(ServerPlayer player, IGravityData data, Cooldown cooldown) {
        data.startCooldown(cooldown, now(player));
        sync(player);
    }

    private static void press(ServerPlayer player, IGravityData data, AbilityType type) {
        State state = state(player);
        long now = now(player);
        switch (type) {
            case M1 -> {
                if (data.isReady(Cooldown.M1, now) && freeHand(player)) state.pressedAt.put(type, now);
            }
            case SINGULARITY -> start(player, data, SkillEntity.Z, Cooldown.Z, 0);
            case ORBITAL -> start(player, data, SkillEntity.X, Cooldown.X, 1);
            case PRISON -> {
                if (data.isReady(Cooldown.C, now) && unlocked(player, data, 2)) state.pressedAt.put(type, now);
            }
            case ASTEROID -> pressV(player, data);
            case SHOOTING_STAR -> state.pressedAt.put(type, now);
        }
    }

    private static void start(ServerPlayer player, IGravityData data, int variant, Cooldown cooldown, int stage) {
        State state = state(player);
        SkillEntity current = state.skills[variant];
        if (current != null && !current.isRemoved()) return;
        if (!data.isReady(cooldown, now(player)) || !unlocked(player, data, stage)) return;
        SkillEntity skill = SkillEntity.spawn(player, variant);
        state.skills[variant] = skill;
    }

    /** First press starts the charge; a press while a meteor is being steered makes it dive. */
    private static void pressV(ServerPlayer player, IGravityData data) {
        State state = state(player);
        CataclysmEntity current = state.cataclysm;
        if (current != null && !current.isRemoved()) {
            current.confirm();
            return;
        }
        if (!data.isReady(Cooldown.V, now(player)) || !unlocked(player, data, 3)) return;
        state.cataclysm = CataclysmEntity.spawn(player);
    }

    /** Starts (or restarts, when the attack ends) the V cooldown. */
    public static void cooldownV(ServerPlayer player) {
        IGravityData data = GravityDataProvider.get(player);
        if (data != null) cast(player, data, Cooldown.V);
    }

    /** The ultimate takes over: nothing else keeps running or can be started. */
    public static void lockForCinematic(ServerPlayer player) {
        stopFlight(player);
        SkillEntity barrage = state(player).skills[SkillEntity.X];
        if (barrage != null && !barrage.isRemoved()) {
            barrage.release(player);
            barrage.discard();
        }
        state(player).pressedAt.clear();
        player.stopRiding();
    }

    private static boolean inCinematic(ServerPlayer player) {
        CataclysmEntity current = state(player).cataclysm;
        return current != null && !current.isRemoved() && current.cinematic();
    }

    /** Called by the skill when it fires: the cooldown starts here. */
    public static void released(ServerPlayer player, SkillEntity skill) {
        IGravityData data = GravityDataProvider.get(player);
        if (data == null) return;
        Cooldown[] cooldowns = {Cooldown.Z, Cooldown.X};
        cast(player, data, cooldowns[skill.getVariant()]);
    }

    private static void release(ServerPlayer player, IGravityData data, AbilityType type) {
        State state = state(player);
        int variant = switch (type) {
            case SINGULARITY -> SkillEntity.Z;
            case ORBITAL -> SkillEntity.X;
            default -> -1;
        };
        if (type == AbilityType.ASTEROID) {
            if (state.cataclysm != null && !state.cataclysm.isRemoved()) state.cataclysm.releaseKey(player);
            return;
        }
        if (variant >= 0) {
            SkillEntity skill = state.skills[variant];
            if (skill != null && !skill.isRemoved()) skill.release(player);
            return;
        }
        Long start = state.pressedAt.remove(type);
        if (type == AbilityType.SHOOTING_STAR && state.flying) {
            stopFlight(player);
            Abilities.launchBoulder(player, true);
            return;
        }
        if (start == null) return;
        long now = now(player);
        long held = now - start;
        switch (type) {
            case M1 -> {
                if (!freeHand(player)) return;
                Abilities.m1(player, data.upgradeStage(), held);
                cast(player, data, Cooldown.M1);
            }
            case PRISON -> {
                boolean awakened = held >= PRISON_HOLD;
                VortexEntity.spawn(player, awakened ? VortexEntity.HELD : VortexEntity.TAP);
                cast(player, data, Cooldown.C);
            }
            case SHOOTING_STAR -> {
                if (data.isReady(Cooldown.F_TAP, now)) {
                    Abilities.launchBoulder(player, false);
                    cast(player, data, Cooldown.F_TAP);
                }
            }
            default -> {
            }
        }
    }

    private static void startFlight(ServerPlayer player, IGravityData data) {
        State state = state(player);
        state.flying = true;
        // mayfly stops the vanilla "flying is not enabled" kick while the client drives the movement.
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            data.setGrantedMayfly(true);
            player.onUpdateAbilities();
        }
        state.flight = GravityAuraEntity.spawn(player, GravityAuraEntity.FLIGHT);
        Combat.sound(player.serverLevel(), player.position(), ModRegistry.LAUNCH.get(), 1.0f, 0.7f);
        sync(player);
    }

    public static void restoreAbilities(ServerPlayer player, IGravityData data) {
        if (!data.grantedMayfly()) return;
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        data.setGrantedMayfly(false);
    }

    private static void stopFlight(ServerPlayer player) {
        State state = state(player);
        IGravityData data = GravityDataProvider.get(player);
        if (!state.flying || data == null) return;
        state.flying = false;
        if (state.flight != null) state.flight.discard();
        state.flight = null;
        state.pressedAt.remove(AbilityType.SHOOTING_STAR);
        restoreAbilities(player, data);
        player.fallDistance = 0;
        data.setLastFlightEndTick((int) now(player));
        cast(player, data, Cooldown.F_FLY);
    }

    public static void tick(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state == null) return;
        IGravityData data = GravityDataProvider.get(player);
        if (data == null || !data.hasGravityFruit() || !player.isAlive() || player.isSpectator()) {
            cancel(player);
            return;
        }
        long now = now(player);
        Long fPressed = state.pressedAt.get(AbilityType.SHOOTING_STAR);
        if (!state.flying && fPressed != null && now - fPressed >= FLIGHT_HOLD
                && !player.isPassenger() && data.isReady(Cooldown.F_FLY, now)) {
            startFlight(player, data);
        }
        if (state.flying) {
            player.fallDistance = 0;
            if (player.isPassenger()) stopFlight(player);
        }
        if (!state.pressedAt.isEmpty() && now % 4 == 0 && state.pressedAt.containsKey(AbilityType.PRISON)) {
            Combat.particles(player.serverLevel(), ParticleTypes.REVERSE_PORTAL, player.position().add(0, 1, 0), 8, 0.5, 0.05);
        }
    }

    /** Ends everything that is currently running for a player (death, logout, dimension change). */
    public static void cancel(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state == null) return;
        stopFlight(player);
        for (int i = 0; i < state.skills.length; i++) {
            if (state.skills[i] != null) state.skills[i].discard();
            state.skills[i] = null;
        }
        state.pressedAt.clear();
        if (state.cataclysm != null) state.cataclysm.discard();
        state.cataclysm = null;
    }

    public static void forget(ServerPlayer player) {
        cancel(player);
        STATES.remove(player.getUUID());
    }

    public static void clear() {
        STATES.clear();
    }

    private AbilityManager() {}
}
