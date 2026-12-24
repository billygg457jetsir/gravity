package com.gravity.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

public class GravityConfig {
    public static class Skill {
        public float damage;
        public int cooldown;      // tick
        public float cost;
        public double range, radius, knockback, strength;
        public int duration, maxTargets;

        public Skill() {}

        Skill(float damage, int cooldown, float cost, double range, double radius,
              double knockback, double strength, int duration, int maxTargets) {
            this.damage = damage; this.cooldown = cooldown; this.cost = cost;
            this.range = range; this.radius = radius; this.knockback = knockback;
            this.strength = strength; this.duration = duration; this.maxTargets = maxTargets;
        }
    }

    // Z, X, C, V, F, M1
    public Skill crush = new Skill(8, 100, 20, 20, 4, 0.4, 1.5, 20, 10);
    public Skill repel = new Skill(6, 140, 25, 0, 7, 1.8, 1.8, 15, 12);
    public Skill blackHole = new Skill(2, 300, 40, 24, 8, 1.0, 1.2, 100, 12);
    public Skill meteor = new Skill(24, 600, 60, 40, 8, 1.6, 1.6, 0, 16);
    public Skill shift = new Skill(3, 120, 15, 0, 5, 1.6, 0.8, 40, 8);
    public Skill combo = new Skill(4, 7, 0, 5, 0, 0.35, 0, 30, 1);

    public float maxEnergy = 100;
    public float energyPerSecond = 5;
    public double particleMultiplier = 1.0;
    public boolean blockDestruction = false;
    public int maxBlocks = 200;
    public boolean friendlyFire = false;

    public static GravityConfig INSTANCE = new GravityConfig();

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("gravity.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(path)) {
                GravityConfig read = gson.fromJson(Files.readString(path), GravityConfig.class);
                if (read != null) INSTANCE = read;
            } else {
                Files.writeString(path, gson.toJson(INSTANCE));
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("gravity").error("Không đọc được gravity.json, giữ cấu hình hiện tại", e);
        }
    }
}
