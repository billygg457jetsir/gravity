package com.gravityfruit.mod.client;

import com.gravityfruit.mod.GravityFruitMod;
import com.gravityfruit.mod.ability.VTimeline;
import com.gravityfruit.mod.config.GravityConfig;
import com.gravityfruit.mod.entity.CataclysmEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client camera for the ultimate. It is rebuilt from the attack entity every frame, so whatever ends
 * the attack (finish, death, disconnect, dimension change) also gives the camera back.
 * While the camera is another entity, vanilla ignores the movement keys.
 */
@Mod.EventBusSubscriber(modid = GravityFruitMod.MODID, value = Dist.CLIENT)
public final class Cinematic {
    private static Marker camera;
    private static CataclysmEntity attack;
    private static CameraType previousView;
    private static int skipped = -1;

    public static boolean active() {
        return camera != null;
    }

    private static CataclysmEntity find(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null || !player.isAlive() || GravityConfig.SKIP_CINEMATIC.get()) return null;
        CataclysmEntity other = null;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof CataclysmEntity found) || !found.cinematic() || found.isRemoved()
                    || found.getId() == skipped) continue;
            if (found.clientOwner() == player) return found;
            // Spectating someone else's ultimate is opt-in, and never pulls a player out of mid air.
            if (GravityConfig.OTHERS_SEE.get() && player.onGround()
                    && found.distanceTo(player) <= GravityConfig.OTHERS_RADIUS.get()) other = found;
        }
        return other;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (camera != null && mc.options.keyShift.isDown() && attack != null) skipped = attack.getId();
        CataclysmEntity found = find(mc);
        if (found == null) {
            stop(mc);
            return;
        }
        attack = found;
        if (camera == null || camera.level() != mc.level) {
            camera = new Marker(EntityType.MARKER, mc.level);
            previousView = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            place(mc, 0);
            mc.setCameraEntity(camera);
        }
        // Shake grows as the body comes closer.
        float t = attack.phaseAge(0);
        if (t >= VTimeline.CRACK && t < VTimeline.PLANET) ClientState.shake(0.4f, 0.04f, 2, 3);
        if (t >= VTimeline.IMPACT && t < VTimeline.DARK) ClientState.shake(0.7f, 0.04f, 3, 5);
    }

    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START && camera != null) place(Minecraft.getInstance(), event.renderTickTime);
    }

    private static void stop(Minecraft mc) {
        if (camera == null) return;
        camera = null;
        attack = null;
        if (mc.player != null) mc.setCameraEntity(mc.player);
        if (previousView != null) mc.options.setCameraType(previousView);
    }

    private static float smooth(float v) {
        v = Mth.clamp(v, 0, 1);
        return v * v * (3 - 2 * v);
    }

    /** One hard cut per shot, as in the video. */
    private static void place(Minecraft mc, float partialTick) {
        if (attack == null || mc.player == null || mc.level == null) return;
        float t = attack.phaseAge(partialTick);
        Vec3 target = attack.target();
        Vec3 forward = attack.forward();
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        double radius = attack.radius();
        Vec3 caster = attack.position();
        Vec3 chest = caster.add(0, 1.3, 0);
        Vec3 space = caster.add(CataclysmEntity.SPACE);
        Vec3 eye;
        Vec3 look;
        boolean inSpace = false;
        if (t < VTimeline.ORB) {
            double p = smooth(t / VTimeline.ORB);
            eye = caster.add(forward.scale(-10 + 3 * p)).add(0, 8 - 2 * p, 0);
            look = caster.add(forward.scale(2)).add(0, 1, 0);
        } else if (t < VTimeline.SPACE) {
            double p = smooth((t - VTimeline.ORB) / (VTimeline.SPACE - VTimeline.ORB));
            eye = chest.add(forward.scale(4.2 - 1.4 * p)).add(side.scale(0.3)).add(0, 0.2, 0);
            look = chest;
        } else if (t < VTimeline.SIDE || (t >= VTimeline.CRACK && t < VTimeline.ARM)) {
            inSpace = true;
            eye = space.add(forward.scale(-24));
            look = space;
        } else if (t < VTimeline.CRACK) {
            eye = chest.add(side.scale(3.6)).add(forward.scale(1.2)).add(0, 0.3, 0);
            look = chest.add(forward.scale(0.5));
        } else if (t < VTimeline.IMPACT) {
            eye = chest.add(forward.scale(2.4)).add(side.scale(1.4)).add(0, -0.3, 0);
            look = chest.add(0, 0.8, 0);
        } else if (t < VTimeline.RETURN) {
            double p = smooth((t - VTimeline.IMPACT) / (VTimeline.RETURN - VTimeline.IMPACT));
            eye = target.add(forward.scale(-radius * (1.5 + 0.6 * p))).add(side.scale(radius * 0.6))
                    .add(0, 5 + radius * 0.4 * p, 0);
            look = target.add(0, 3, 0);
        } else {
            double p = smooth((t - VTimeline.RETURN) / (VTimeline.END - VTimeline.RETURN));
            Vec3 from = target.add(forward.scale(-radius * 2.1)).add(side.scale(radius * 0.6)).add(0, 5 + radius * 0.4, 0);
            Vec3 home = mc.player.getEyePosition();
            eye = from.lerp(home, p);
            look = target.add(0, 3, 0).lerp(home.add(mc.player.getLookAngle().scale(8)), p);
        }
        // Keep the camera out of walls; the space shots are far above everything.
        if (!inSpace && t < VTimeline.RETURN) {
            Vec3 anchor = t < VTimeline.IMPACT ? chest : target.add(0, 4, 0);
            HitResult wall = mc.level.clip(new ClipContext(anchor, eye, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            if (wall.getType() != HitResult.Type.MISS) eye = wall.getLocation().lerp(anchor, 0.08);
        }

        Vec3 to = look.subtract(eye);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        float pitch = (float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG);
        double y = eye.y - camera.getEyeHeight();
        camera.setPos(eye.x, y, eye.z);
        camera.xo = camera.xOld = eye.x;
        camera.yo = camera.yOld = y;
        camera.zo = camera.zOld = eye.z;
        camera.setYRot(yaw);
        camera.setXRot(pitch);
        camera.yRotO = yaw;
        camera.xRotO = pitch;
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        if (active()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void hud(RenderGuiOverlayEvent.Pre event) {
        if (active() && !event.getOverlay().id().getNamespace().equals(GravityFruitMod.MODID)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor event) {
        if (!active() || attack == null) return;
        float t = attack.phaseAge((float) event.getPartialTick());
        float dark = Mth.clamp((t - VTimeline.FLASH1) / 8, 0, 1) * (1 - Mth.clamp((t - VTimeline.RETURN) / 20, 0, 1));
        event.setRed(Mth.lerp(dark, event.getRed(), 0.03f));
        event.setGreen(Mth.lerp(dark, event.getGreen(), 0.0f));
        event.setBlue(Mth.lerp(dark, event.getBlue(), 0.08f));
    }

    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        stop(Minecraft.getInstance());
        skipped = -1;
    }

    private Cinematic() {}
}
