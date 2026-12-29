package com.ic2port.fabric.v121.item;

import com.ic2port.fabric.v121.network.Ic2Packets1201;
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
import com.ic2port.fabric.v121.ModSounds1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import java.util.List;

/**
 * Nano Saber: toggleable energy sword (4 inactive damage vs 20 active damage, continuous EU drain).
 */
public final class NanoSaberItem1201 extends Item implements Ic2Packets1201.ModeSwitchableItem {
    public static final long CAPACITY = 160_000;
    public static final ThreadLocal<Float> PRE_ATTACK_COOLDOWN = new ThreadLocal<>();
    private static final long ENERGY_PER_HIT = 400;
    private static final long ENERGY_PER_BLOCK = 80;
    private static final long DRAIN_HOTBAR_CHUNK = 64;
    private static final long DRAIN_INV_CHUNK = 16;
    private static final long TOGGLE_COST = 10;

    public NanoSaberItem1201(Settings settings) {
        super(settings.maxCount(1).attributeModifiers(buildAttributes(3.0)));
    }

    private static net.minecraft.component.type.AttributeModifiersComponent buildAttributes(double dmg) {
        return net.minecraft.component.type.AttributeModifiersComponent.builder()
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                        new EntityAttributeModifier(BASE_ATTACK_DAMAGE_MODIFIER_ID,
                                dmg, EntityAttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.component.type.AttributeModifierSlot.MAINHAND)
                .add(EntityAttributes.GENERIC_ATTACK_SPEED,
                        new EntityAttributeModifier(BASE_ATTACK_SPEED_MODIFIER_ID,
                                -2.4, EntityAttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.component.type.AttributeModifierSlot.MAINHAND)
                .build();
    }

    public static void syncAttributes(ItemStack stack) {
        if (!(stack.getItem() instanceof NanoSaberItem1201 saber)) return;
        double dmg = Math.max(0.0, saber.currentDamage(stack) - 1.0);
        var baseComp = buildAttributes(dmg); /* BUG-49 */
        var curComp = stack.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (curComp != null && !curComp.modifiers().isEmpty()) {
            var mb = net.minecraft.component.type.AttributeModifiersComponent.builder();
            for (var e : curComp.modifiers()) {
                var eid = e.modifier().id();
                if (!eid.equals(BASE_ATTACK_DAMAGE_MODIFIER_ID) && !eid.equals(BASE_ATTACK_SPEED_MODIFIER_ID)) mb.add(e.attribute(), e.modifier(), e.slot());
            }
            for (var e : baseComp.modifiers()) mb.add(e.attribute(), e.modifier(), e.slot());
            var built = mb.build();
            //? if <1.21.5 {
            if (!curComp.showInTooltip()) built = built.withShowInTooltip(false);
            //? }
            stack.set(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, built);
        } else {
            stack.set(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, baseComp);
        }
    }

    public static long capacity() { return CAPACITY; }

    public static long charge(ItemStack stack) {
        return Math.max(0L, Math.min(CAPACITY, com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v121.util.Nbt121.getLong(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        com.ic2port.fabric.v121.util.ItemNbt1206.putLong(stack, "charge", Math.max(0, Math.min(CAPACITY, amount)));
        syncAttributes(stack);
    }

    public static boolean isActive(ItemStack stack) {
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "active");
    }

    public static void setActive(ItemStack stack, boolean active) {
        com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "active", active);
        syncAttributes(stack);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient) {
            boolean wasActive = isActive(stack);
            long stored = charge(stack);

            if (!wasActive && stored < ENERGY_PER_HIT + TOGGLE_COST) {
                user.sendMessage(Text.translatable("message.ic2port.saber_low_charge"), true);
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

            user.sendMessage(Text.translatable(isActive(stack) ? "message.ic2port.saber_on" : "message.ic2port.saber_off"), true);
        }

        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
        boolean next = !isActive(stack);
        if (next && charge(stack) < ENERGY_PER_HIT + TOGGLE_COST) {
            player.sendMessage(Text.translatable("message.ic2port.saber_low_charge"), true);
            return;
        }
        setActive(stack, next);
        if (next) setCharge(stack, charge(stack) - TOGGLE_COST);
        com.ic2port.fabric.v121.util.World121.entityWorld(player).playSound(null, player.getBlockPos(),
                next ? ModSounds1201.NANO_SABER_POWERUP : SoundEvents.BLOCK_BEACON_DEACTIVATE,
                SoundCategory.PLAYERS, 0.8f, next ? 1.0f : 0.8f);
        player.sendMessage(Text.translatable(next ? "message.ic2port.saber_on" : "message.ic2port.saber_off"), true);
    }

    //? if <1.21.5 {
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        tickSaber121(stack, world, entity, (slot >= 0 && slot < 9));
    }
    //? } else {
    /*@Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.world.ServerWorld world, Entity entity, EquipmentSlot slot) {
        tickSaber121(stack, world, entity, slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND);
    }*/
    //? }

    private void tickSaber121(ItemStack stack, World world, Entity entity, boolean inHotbarSlot) {
        if (world.isClient || !isActive(stack) || !(entity instanceof PlayerEntity player)) return;
        boolean inHotbar = inHotbarSlot || player.getOffHandStack() == stack;
        if (!inHotbar) {
            var inv = player.getInventory();
            for (int i = 0; i < 9; i++) {
                if (inv.getStack(i) == stack) {
                    inHotbar = true;
                    break;
                }
            }
        }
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
    public float getMiningSpeed(ItemStack stack, BlockState state) {
        if (isActive(stack) && charge(stack) >= ENERGY_PER_BLOCK) {
            return state.isOf(Blocks.COBWEB) ? 50.0f : 4.0f;
        }
        return super.getMiningSpeed(stack, state);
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



    //? if <1.21.5 {
    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        onSaberHit(stack, target, attacker);
        return true;
    }
    //? } else {
    /*@Override
    public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        onSaberHit(stack, target, attacker);
    }*/
    //? }

    private void onSaberHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (com.ic2port.fabric.v121.util.World121.entityWorld(attacker).isClient || !isActive(stack)) return;

        long stored = charge(stack);
        if (stored >= ENERGY_PER_HIT) {
            long next = stored - ENERGY_PER_HIT;
            setCharge(stack, next);
            if (next == 0) setActive(stack, false);
            boolean creativeTarget = target instanceof PlayerEntity tp && tp.getAbilities().creativeMode;
            Float preCooldown = PRE_ATTACK_COOLDOWN.get();
            boolean strongHit = !(attacker instanceof PlayerEntity ap)
                    || (preCooldown != null ? preCooldown : ap.getAttackCooldownProgress(0.5f)) >= 0.8f;
            if (!creativeTarget && strongHit) {
                // Drain charged Nano (48k EU) and Quantum (300k EU) armor pieces on active full-strength saber hit
                for (EquipmentSlot eq : new EquipmentSlot[]{
                        EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack armor = target.getEquippedStack(eq);
                    if (armor.getItem() instanceof ElectricArmorItem1201 ea) {
                        String aid = ea.spec().id();
                        long strip = aid.startsWith("quantum_") ? 300_000L
                                : (aid.startsWith("nano_") ? 48_000L : 0L);
                        if (strip > 0L) ChargeableItem1201.extract(armor, strip);
                    }
                }
            }
            com.ic2port.fabric.v121.util.World121.entityWorld(attacker).playSound(null, attacker.getBlockPos(),
                    ModSounds1201.NANO_SABER_SWING,
                    SoundCategory.PLAYERS, 0.7f, 1.0f);
        } else {
            setActive(stack, false);
            if (attacker instanceof PlayerEntity player) {
                player.sendMessage(Text.translatable("message.ic2port.saber_depleted"), true);
            }
        }
    }

    public float currentDamage(ItemStack stack) {
        return isActive(stack) && charge(stack) >= ENERGY_PER_HIT ? getActiveAttackDamage() : 4.0f;
    }

    public float getActiveAttackDamage() {
        return 20.0f;  // High damage when active
    }

    public boolean isSuitableFor(BlockState state) {
        return state.isOf(Blocks.COBWEB);
    }

    @Override
    public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override
    public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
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

    //? if <1.21.5 {
    @Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, java.util.List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        addTooltip121_stack(stack, context, tooltip, type);
    }
    //? } else {
    /*@Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent _td, java.util.function.Consumer<Text> _out, net.minecraft.item.tooltip.TooltipType type) {
        java.util.List<Text> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }*/
    //? }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        tooltip.add(Text.translatable("tooltip.ic2port.charge", charge(stack), CAPACITY));
        tooltip.add(Text.translatable("tooltip.ic2port.tier", "HV"));
        tooltip.add(Text.translatable("tooltip.ic2port.saber_active",
                Text.translatable(isActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
    }
}
