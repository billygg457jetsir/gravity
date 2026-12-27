package com.gravityfruit.mod.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * SERVER: gameplay numbers (serverconfig/gravityfruit-server.toml, synced to clients).
 * CLIENT: visual intensity (config/gravityfruit-client.toml).
 * The reference video shows none of the gameplay numbers: every default here is an estimate.
 */
public final class GravityConfig {
    /** Settings of one move. Cooldown in ticks, radius and range in blocks, damage in health points. */
    public record Move(ForgeConfigSpec.IntValue cooldown, ForgeConfigSpec.DoubleValue damage,
                       ForgeConfigSpec.DoubleValue radius, ForgeConfigSpec.DoubleValue knockback,
                       ForgeConfigSpec.DoubleValue range) {
    }

    public static final ForgeConfigSpec SERVER_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Move Z;
    public static final Move X;
    public static final Move V;
    public static final ForgeConfigSpec.DoubleValue METEOR_SIZE;
    public static final ForgeConfigSpec.DoubleValue METEOR_SPEED;
    public static final ForgeConfigSpec.DoubleValue STEERING;
    public static final ForgeConfigSpec.DoubleValue STEERING_RANGE;
    public static final ForgeConfigSpec.IntValue CONTROL_TICKS;
    public static final ForgeConfigSpec.IntValue CHARGE_TICKS;
    public static final ForgeConfigSpec.IntValue CINEMATIC_TICKS;
    public static final ForgeConfigSpec.DoubleValue CELESTIAL_SIZE;
    public static final ForgeConfigSpec.DoubleValue ULT_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue ULT_RADIUS;
    public static final ForgeConfigSpec.DoubleValue ULT_KNOCKBACK;
    public static final ForgeConfigSpec.BooleanValue OTHERS_SEE;
    public static final ForgeConfigSpec.DoubleValue OTHERS_RADIUS;
    public static final ForgeConfigSpec.BooleanValue TERRAIN;
    public static final ForgeConfigSpec.BooleanValue SKIP_CINEMATIC;
    public static final ForgeConfigSpec.DoubleValue STAR_FLIGHT_SPEED;
    public static final ForgeConfigSpec.DoubleValue PLAYER_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue BOSS_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue VERTICAL_RANGE;
    public static final ForgeConfigSpec.BooleanValue FRIENDLY_FIRE;
    public static final ForgeConfigSpec.DoubleValue PARTICLE_DENSITY;
    public static final ForgeConfigSpec.BooleanValue SCREEN_FLASH;
    public static final ForgeConfigSpec.DoubleValue SHAKE_SCALE;

    static {
        ForgeConfigSpec.Builder server = new ForgeConfigSpec.Builder();
        Z = move(server, "z_gravity_push", 200, 10, 9, 1.8, 0);
        X = move(server, "x_gravity_obeisance", 180, 12, 7, 0.6, 24);
        V = move(server, "v_meteor_control", 360, 24, 9, 1.6, 48);
        server.push("v_meteor");
        METEOR_SIZE = server.defineInRange("meteorSize", 3.0, 1.0, 10.0);
        METEOR_SPEED = server.defineInRange("flightSpeed", 0.8, 0.1, 4.0);
        STEERING = server.defineInRange("steeringSensitivity", 0.15, 0.01, 1.0);
        STEERING_RANGE = server.defineInRange("maxSteeringRange", 64.0, 8.0, 128.0);
        CONTROL_TICKS = server.comment("Auto dive after this long").defineInRange("maxControlTicks", 200, 20, 1200);
        server.pop();
        server.push("v_cataclysm");
        CHARGE_TICKS = server.defineInRange("chargeTicks", 30, 5, 200);
        CINEMATIC_TICKS = server.defineInRange("cinematicTicks", 220, 120, 600);
        CELESTIAL_SIZE = server.defineInRange("celestialSize", 14.0, 4.0, 30.0);
        ULT_DAMAGE = server.defineInRange("damage", 60.0, 0.0, 1000.0);
        ULT_RADIUS = server.defineInRange("radius", 22.0, 4.0, 48.0);
        ULT_KNOCKBACK = server.defineInRange("knockback", 2.5, 0.0, 10.0);
        OTHERS_SEE = server.comment("Nearby players get the camera sequence too")
                .define("othersSeeCinematic", false);
        OTHERS_RADIUS = server.defineInRange("othersRadius", 64.0, 8.0, 128.0);
        server.pop();
        TERRAIN = server.define("breakBlocks", true);
        PLAYER_MULTIPLIER = server.defineInRange("playerDamageMultiplier", 1.0, 0.0, 10.0);
        BOSS_MULTIPLIER = server.defineInRange("bossDamageMultiplier", 1.0, 0.0, 10.0);
        VERTICAL_RANGE = server.defineInRange("verticalHitRange", 8.0, 1.0, 32.0);
        STAR_FLIGHT_SPEED = server.comment("F flight, blocks per tick (the old fixed value was 1.35)")
                .defineInRange("shootingStarFlightSpeed", 0.65, 0.2, 2.0);
        FRIENDLY_FIRE = server.define("friendlyFire", false);
        SERVER_SPEC = server.build();

        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        PARTICLE_DENSITY = client.comment("Smoke, sparks and rocks: 0.25 = low, 1 = normal")
                .defineInRange("particleDensity", 1.0, 0.1, 2.0);
        SCREEN_FLASH = client.define("screenFlash", true);
        SHAKE_SCALE = client.defineInRange("cameraShakeScale", 1.0, 0.0, 2.0);
        SKIP_CINEMATIC = client.define("skipCinematic", false);
        CLIENT_SPEC = client.build();
    }

    private static Move move(ForgeConfigSpec.Builder b, String name, int cooldown, double damage,
                             double radius, double knockback, double range) {
        b.push(name);
        Move move = new Move(b.defineInRange("cooldownTicks", cooldown, 0, 72000),
                b.defineInRange("damage", damage, 0.0, 1000.0),
                b.defineInRange("radius", radius, 1.0, 32.0),
                b.defineInRange("knockback", knockback, 0.0, 10.0),
                b.defineInRange("range", range, 0.0, 96.0));
        b.pop();
        return move;
    }

    private GravityConfig() {}
}
