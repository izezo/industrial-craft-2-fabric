package com.ic2port.fabric.v1201.item;

import com.ic2port.fabric.v1201.network.Ic2Packets1201;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * Nano Saber: toggleable energy sword (4 inactive damage vs 20 active damage, continuous EU drain).
 */
public final class NanoSaberItem1201 extends Item implements Ic2Packets1201.ModeSwitchableItem {
    public static final long CAPACITY = 160_000;
    private static final long ENERGY_PER_HIT = 400;
    private static final long ENERGY_PER_BLOCK = 80;
    private static final long DRAIN_HOTBAR_CHUNK = 64;
    private static final long DRAIN_INV_CHUNK = 16;
    private static final long TOGGLE_COST = 10;

    public NanoSaberItem1201(Settings settings) {
        super(settings.maxCount(1).maxDamage(-1));
    }

    public static long capacity() { return CAPACITY; }

    public static long charge(ItemStack stack) {
        return stack.getNbt() == null ? 0 : stack.getNbt().getLong("charge");
    }

    public static void setCharge(ItemStack stack, long amount) {
        stack.getOrCreateNbt().putLong("charge", Math.max(0, Math.min(CAPACITY, amount)));
    }

    public static boolean isActive(ItemStack stack) {
        return stack.getNbt() != null && stack.getNbt().getBoolean("active");
    }

    public static void setActive(ItemStack stack, boolean active) {
        stack.getOrCreateNbt().putBoolean("active", active);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient) {
            boolean wasActive = isActive(stack);
            long stored = charge(stack);

            if (!wasActive && stored < TOGGLE_COST) {
                user.sendMessage(Text.translatable("message.ic2port.saber_low_charge"), true);
                return TypedActionResult.fail(stack);
            }

            // Toggle active state (turning off costs 0 EU)
            setActive(stack, !wasActive);
            if (!wasActive) setCharge(stack, stored - TOGGLE_COST);

            // Play sound
            if (wasActive) {
                world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_BEACON_DEACTIVATE,
                        net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 0.8f);
            } else {
                world.playSound(null, user.getBlockPos(), com.ic2port.fabric.v1201.ModSounds1201.NANO_SABER_POWERUP,
                        net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 1.0f);
            }

            user.sendMessage(Text.translatable(isActive(stack) ? "message.ic2port.saber_on" : "message.ic2port.saber_off"), true);
        }

        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        boolean next = !isActive(stack);
        if (next && charge(stack) < TOGGLE_COST) {
            player.sendMessage(Text.translatable("message.ic2port.saber_low_charge"), true);
            return;
        }
        setActive(stack, next);
        if (next) setCharge(stack, charge(stack) - TOGGLE_COST);
        player.getWorld().playSound(null, player.getBlockPos(),
                next ? com.ic2port.fabric.v1201.ModSounds1201.NANO_SABER_POWERUP : SoundEvents.BLOCK_BEACON_DEACTIVATE,
                net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, next ? 1.0f : 0.8f);
        player.sendMessage(Text.translatable(next ? "message.ic2port.saber_on" : "message.ic2port.saber_off"), true);
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isClient || !isActive(stack) || !(entity instanceof PlayerEntity player)) return;
        if (player.getAbilities().creativeMode) return;
        boolean inHotbar = (slot >= 0 && slot < 9) || player.getOffHandStack() == stack;
        int period = inHotbar ? 16 : 64;
        if (world.getTime() % period != 0L) return;
        long drain = inHotbar ? DRAIN_HOTBAR_CHUNK : DRAIN_INV_CHUNK;
        long stored = charge(stack);
        if (stored >= drain) {
            setCharge(stack, stored - drain);
        } else {
            setCharge(stack, 0);
            setActive(stack, false);
        }
    }

    @Override
    public float getMiningSpeedMultiplier(ItemStack stack, net.minecraft.block.BlockState state) {
        if (isActive(stack) && charge(stack) >= ENERGY_PER_BLOCK) {
            return state.isOf(net.minecraft.block.Blocks.COBWEB) ? 50.0f : 4.0f;
        }
        return super.getMiningSpeedMultiplier(stack, state);
    }

    @Override
    public boolean postMine(ItemStack stack, World world, net.minecraft.block.BlockState state,
            net.minecraft.util.math.BlockPos pos, LivingEntity miner) {
        if (!world.isClient && isActive(stack) && state.getHardness(world, pos) != 0.0f
                && !(miner instanceof PlayerEntity p && p.getAbilities().creativeMode)) {
            long stored = charge(stack);
            if (stored >= ENERGY_PER_BLOCK) setCharge(stack, stored - ENERGY_PER_BLOCK);
            else {
                setCharge(stack, 0);
                setActive(stack, false);
            }
        }
        return true;
    }

    @Override
    public com.google.common.collect.Multimap<net.minecraft.entity.attribute.EntityAttribute, net.minecraft.entity.attribute.EntityAttributeModifier> getAttributeModifiers(
            ItemStack stack, net.minecraft.entity.EquipmentSlot slot) {
        if (slot == net.minecraft.entity.EquipmentSlot.MAINHAND) {
            var builder = com.google.common.collect.ImmutableMultimap.<net.minecraft.entity.attribute.EntityAttribute, net.minecraft.entity.attribute.EntityAttributeModifier>builder();
            double dmg = Math.max(0.0, currentDamage(stack) - 1.0);
            builder.put(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE,
                    new net.minecraft.entity.attribute.EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID,
                            "Weapon modifier", dmg, net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADDITION));
            builder.put(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_SPEED,
                    new net.minecraft.entity.attribute.EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID,
                            "Weapon modifier", -2.4, net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADDITION));
            return builder.build();
        }
        return super.getAttributeModifiers(stack, slot);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getWorld().isClient || !isActive(stack)) return true;

        long stored = charge(stack);
        if (stored >= ENERGY_PER_HIT) {
            setCharge(stack, stored - ENERGY_PER_HIT);
            // Drain charged Nano (48k EU) and Quantum (300k EU) armor pieces on active saber hit
            for (net.minecraft.entity.EquipmentSlot eq : new net.minecraft.entity.EquipmentSlot[]{
                    net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                    net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET}) {
                ItemStack armor = target.getEquippedStack(eq);
                if (armor.getItem() instanceof ElectricArmorItem1201 ea) {
                    String aid = ea.spec().id();
                    long strip = aid.startsWith("quantum_") ? 300_000L
                            : (aid.startsWith("nano_") ? 48_000L : 0L);
                    if (strip > 0L) ChargeableItem1201.extract(armor, strip);
                }
            }
            attacker.getWorld().playSound(null, attacker.getBlockPos(),
                    com.ic2port.fabric.v1201.ModSounds1201.NANO_SABER_SWING,
                    net.minecraft.sound.SoundCategory.PLAYERS, 0.7f, 1.0f);
        } else {
            setActive(stack, false);
            if (attacker instanceof PlayerEntity player) {
                player.sendMessage(Text.translatable("message.ic2port.saber_depleted"), true);
            }
        }
        return true;
    }

    public float currentDamage(ItemStack stack) {
        return isActive(stack) && charge(stack) >= ENERGY_PER_HIT ? getActiveAttackDamage() : 4.0f;
    }

    public float getActiveAttackDamage() {
        return 20.0f;  // High damage when active
    }

    @Override
    public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override
    public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return isActive(oldStack) != isActive(newStack);
    }

    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / CAPACITY);
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        return isActive(stack) ? 0x00FF00 : 0x4AA3FF;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return isActive(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, @org.jetbrains.annotations.Nullable World world,
            java.util.List<Text> tooltip, net.minecraft.client.item.TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.ic2port.charge", charge(stack), CAPACITY));
        tooltip.add(Text.translatable("tooltip.ic2port.saber_active",
                Text.translatable(isActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
    }
}
