package com.gravity;

import com.gravity.data.PlayerData;
import com.gravity.net.Net;
import com.gravity.skill.Vfx;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

public class GravityFruitItem extends Item {
    public GravityFruitItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        boolean has = world.isClient ? ModContent.CLIENT_HAS_POWER.getAsBoolean()
                : PlayerData.has((ServerPlayerEntity) user);
        if (has) {
            if (!world.isClient) user.sendMessage(Text.translatable("msg.gravity.already"), true);
            return TypedActionResult.fail(user.getStackInHand(hand));
        }
        return super.use(world, user, hand);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        ItemStack result = super.finishUsing(stack, world, user);
        if (user instanceof ServerPlayerEntity p && !PlayerData.has(p)) {
            PlayerData.set(p, true);
            ServerWorld sw = p.getServerWorld();
            Vfx.burst(sw, ModContent.ENERGY, p.getPos().add(0, 1, 0), 60, 0.35);
            Vfx.ring(sw, ModContent.RING, p.getPos().add(0, 0.2, 0), 2.0, 24);
            Vfx.sound(sw, p.getPos(), ModContent.S_EAT, 1.5f, 1f);
            p.sendMessage(Text.translatable("msg.gravity.obtained").formatted(Formatting.LIGHT_PURPLE), false);
            Net.sync(p);
        }
        return result;
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world instanceof ServerWorld sw && entity instanceof LivingEntity living && entity.age % 8 == 0
                && (selected || living.getOffHandStack() == stack)) {
            sw.spawnParticles(ModContent.ENERGY, entity.getX(), entity.getY() + 0.9, entity.getZ(), 2, 0.35, 0.3, 0.35, 0.01);
        }
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("item.gravity.gravity_fruit.tooltip").formatted(Formatting.DARK_PURPLE));
    }
}
