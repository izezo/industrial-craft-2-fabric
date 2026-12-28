package com.ic2port.fabric.v116.item;

import com.ic2port.fabric.v116.network.Ic2Packets1201;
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
import com.ic2port.fabric.v116.ModSounds1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import java.util.List;

/**
 * Nano Saber: toggleable energy sword (4 inactive damage vs 20 active damage, continuous EU drain).
 */
public final class NanoSaberItem1201 extends Item
        implements Ic2Packets1201.ModeSwitchableItem, net.fabricmc.fabric.api.tool.attribute.v1.DynamicAttributeTool {
    public static final long CAPACITY = 160_000;
    public static final ThreadLocal<Float> PRE_ATTACK_COOLDOWN = new ThreadLocal<>();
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
        return Math.max(0L, Math.min(CAPACITY, stack.getTag() == null ? 0 : stack.getTag().getLong("charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        stack.getOrCreateTag().putLong("charge", Math.max(0, Math.min(CAPACITY, amount)));
    }

    public static boolean isActive(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean("active");
    }

    public static void setActive(ItemStack stack, boolean active) {
        stack.getOrCreateTag().putBoolean("active", active);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient) {
            boolean wasActive = isActive(stack);
            long stored = charge(stack);

            if (!wasActive && stored < ENERGY_PER_HIT + TOGGLE_COST) {
                user.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.saber_low_charge"), true);
                return TypedActionResult.fail(stack);
            }

            // Toggle active state (turning off costs 0 EU)
            setActive(stack, !wasActive);
            if (!wasActive) setCharge(stack, stored - TOGGLE_COST);

            // Play sound
            if (wasActive) {
                world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_BEACON_DEACTIVATE,
                        SoundCategory.PLAYERS, 0.55f, 0.8f);
            } else {
                world.playSound(null, user.getBlockPos(), ModSounds1201.NANO_SABER_POWERUP,
                        SoundCategory.PLAYERS, 0.55f, 1.0f);
            }

            user.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable(isActive(stack) ? "message.ic2port.saber_on" : "message.ic2port.saber_off"), true);
        }

        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        boolean next = !isActive(stack);
        if (next && charge(stack) < ENERGY_PER_HIT + TOGGLE_COST) {
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.saber_low_charge"), true);
            return;
        }
        setActive(stack, next);
        if (next) setCharge(stack, charge(stack) - TOGGLE_COST);
        player.world.playSound(null, player.getBlockPos(),
                next ? ModSounds1201.NANO_SABER_POWERUP : SoundEvents.BLOCK_BEACON_DEACTIVATE,
                SoundCategory.PLAYERS, 0.8f, next ? 1.0f : 0.8f);
        player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable(next ? "message.ic2port.saber_on" : "message.ic2port.saber_off"), true);
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isClient || !isActive(stack) || !(entity instanceof PlayerEntity)) return; PlayerEntity player = (PlayerEntity) (entity); 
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
    public float getMiningSpeedMultiplier(ItemStack stack, BlockState state) {
        if (isActive(stack) && charge(stack) >= ENERGY_PER_BLOCK) {
            return com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.COBWEB) ? 50.0f : 4.0f;
        }
        return super.getMiningSpeedMultiplier(stack, state);
    }

    @Override
    public boolean postMine(ItemStack stack, World world, BlockState state,
            BlockPos pos, LivingEntity miner) {
        if (!world.isClient && isActive(stack) && state.getHardness(world, pos) != 0.0f) {
            long stored = charge(stack);
            if (stored >= ENERGY_PER_BLOCK) {
                long next = stored - ENERGY_PER_BLOCK;
                setCharge(stack, next);
                if (next == 0) setActive(stack, false);
            } else {
                setCharge(stack, 0);
                setActive(stack, false);
            }
        }
        return true;
    }

    @Override public com.google.common.collect.Multimap<EntityAttribute, EntityAttributeModifier> getDynamicModifiers(
            EquipmentSlot slot, ItemStack stack, LivingEntity user) {
        return getAttributeModifiers(stack, slot);
    }

    public com.google.common.collect.Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(
            ItemStack stack, EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            com.google.common.collect.ImmutableMultimap.Builder<net.minecraft.entity.attribute.EntityAttribute, net.minecraft.entity.attribute.EntityAttributeModifier> builder = com.google.common.collect.ImmutableMultimap.<EntityAttribute, EntityAttributeModifier>builder();
            double dmg = Math.max(0.0, currentDamage(stack) - 1.0);
            builder.put(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                    new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID,
                            "Weapon modifier", dmg, EntityAttributeModifier.Operation.ADDITION));
            builder.put(EntityAttributes.GENERIC_ATTACK_SPEED,
                    new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID,
                            "Weapon modifier", -2.4, EntityAttributeModifier.Operation.ADDITION));
            return builder.build();
        }
        return super.getAttributeModifiers(slot);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.world.isClient || !isActive(stack)) return true;

        long stored = charge(stack);
        if (stored >= ENERGY_PER_HIT) {
            long next = stored - ENERGY_PER_HIT;
            setCharge(stack, next);
            if (next == 0) setActive(stack, false);
            boolean creativeTarget = target instanceof PlayerEntity && ((PlayerEntity) target).abilities.creativeMode;
            Float preCooldown = PRE_ATTACK_COOLDOWN.get();
            boolean strongHit = !(attacker instanceof PlayerEntity)
                    || (preCooldown != null ? preCooldown : ((PlayerEntity) attacker).getAttackCooldownProgress(0.5f)) >= 0.8f;
            if (!creativeTarget && strongHit) {
                // Drain charged Nano (48k EU) and Quantum (300k EU) armor pieces on active full-strength saber hit
                for (EquipmentSlot eq : new EquipmentSlot[]{
                        EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack armor = target.getEquippedStack(eq);
                    if (armor.getItem() instanceof ElectricArmorItem1201) { ElectricArmorItem1201 ea = (ElectricArmorItem1201) (armor.getItem()); 
                        String aid = ea.spec().id();
                        long strip = aid.startsWith("quantum_") ? 300_000L
                                : (aid.startsWith("nano_") ? 48_000L : 0L);
                        if (strip > 0L) ChargeableItem1201.extract(armor, strip);
                    }
                }
            }
            attacker.world.playSound(null, attacker.getBlockPos(),
                    ModSounds1201.NANO_SABER_SWING,
                    SoundCategory.PLAYERS, 0.7f, 1.0f);
        } else {
            setActive(stack, false);
            if (attacker instanceof PlayerEntity) { PlayerEntity player = (PlayerEntity) (attacker); 
                player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.saber_depleted"), true);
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

    public boolean isSuitableFor(BlockState state) {
        return com.ic2port.fabric.v116.util.Misc116.isOf(state, Blocks.COBWEB);
    }

    public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return isActive(oldStack) != isActive(newStack);
    }

    public boolean isItemBarVisible(ItemStack stack) {
        return true;
    }

    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / CAPACITY);
    }

    public int getItemBarColor(ItemStack stack) {
        return isActive(stack) ? 0x00FF00 : 0x4AA3FF;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return isActive(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, @org.jetbrains.annotations.Nullable World world,
            List<Text> tooltip, TooltipContext context) {
        tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.charge", charge(stack), CAPACITY));
        tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.tier", "HV"));
        tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.saber_active",
                com.ic2port.fabric.v116.util.Text119.translatable(isActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
    }
}
