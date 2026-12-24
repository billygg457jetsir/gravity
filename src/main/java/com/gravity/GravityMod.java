package com.gravity;

import com.gravity.config.GravityConfig;
import com.gravity.data.PlayerData;
import com.gravity.net.Net;
import com.gravity.skill.Scheduler;
import com.gravity.skill.SkillManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;

public class GravityMod implements ModInitializer {
    public static final String MOD_ID = "gravity";

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        GravityConfig.load();
        ModContent.register();
        Net.registerServer();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Scheduler.tick();
            SkillManager.tick(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Scheduler.clear();
            SkillManager.clear();
        });

        // M1: chỉ thay đòn đánh tay không. Trả về SUCCESS để chặn sát thương vanilla.
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (player.isSpectator() || !player.getMainHandStack().isEmpty() || !(entity instanceof LivingEntity target)) {
                return ActionResult.PASS;
            }
            if (world.isClient) {
                return ModContent.CLIENT_HAS_POWER.getAsBoolean() ? ActionResult.SUCCESS : ActionResult.PASS;
            }
            ServerPlayerEntity sp = (ServerPlayerEntity) player;
            if (!PlayerData.has(sp)) return ActionResult.PASS;
            SkillManager.combo(sp, target);
            return ActionResult.SUCCESS;
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
                CommandManager.literal("gravity").requires(s -> s.hasPermissionLevel(2))
                        .then(CommandManager.literal("reset").executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            PlayerData.set(p, false);
                            Net.sync(p);
                            ctx.getSource().sendFeedback(() -> Text.translatable("msg.gravity.reset"), false);
                            return 1;
                        }))
                        .then(CommandManager.literal("reload").executes(ctx -> {
                            GravityConfig.load();
                            ctx.getSource().sendFeedback(() -> Text.translatable("msg.gravity.reload"), false);
                            return 1;
                        }))));
    }
}
