package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.ModSounds1201;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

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

    public NanoSaberItem1201(Properties settings) {
        super(settings.stacksTo(1).attributes(buildAttributes(3.0)));
    }

    private static net.minecraft.world.item.component.ItemAttributeModifiers buildAttributes(double dmg) {
        return net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                                dmg, AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID,
                                -2.4, AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .build();
    }

    public static void syncAttributes(ItemStack stack) {
        if (!(stack.getItem() instanceof NanoSaberItem1201 saber)) return;
        double dmg = Math.max(0.0, saber.currentDamage(stack) - 1.0);
        var baseComp = buildAttributes(dmg); /* BUG-49 */
        var curComp = stack.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
        if (curComp != null && !curComp.modifiers().isEmpty()) {
            var mb = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
            for (var e : curComp.modifiers()) {
                var eid = e.modifier().id();
                if (!eid.equals(BASE_ATTACK_DAMAGE_ID) && !eid.equals(BASE_ATTACK_SPEED_ID)) mb.add(e.attribute(), e.modifier(), e.slot());
            }
            for (var e : baseComp.modifiers()) mb.add(e.attribute(), e.modifier(), e.slot());
            stack.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, mb.build());
        } else {
            stack.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, baseComp);
        }
    }

    public static long capacity() { return CAPACITY; }

    public static long charge(ItemStack stack) {
        return Math.max(0L, Math.min(CAPACITY, com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? 0 : com.ic2port.fabric.v26.util.Nbt121.getLong(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        com.ic2port.fabric.v26.util.ItemNbt1206.putLong(stack, "charge", Math.max(0, Math.min(CAPACITY, amount)));
        syncAttributes(stack);
    }

    public static boolean isActive(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "active");
    }

    public static void setActive(ItemStack stack, boolean active) {
        com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "active", active);
        syncAttributes(stack);
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);

        if (!world.isClientSide()) {
            boolean wasActive = isActive(stack);
            long stored = charge(stack);

            if (!wasActive && stored < ENERGY_PER_HIT + TOGGLE_COST) {
                user.sendOverlayMessage(Component.translatable("message.ic2port.saber_low_charge"));
                return com.ic2port.fabric.v26.util.Res121.fail(stack);
            }

            // Toggle active state (turning off costs 0 EU)
            setActive(stack, !wasActive);
            if (!wasActive) setCharge(stack, stored - TOGGLE_COST);

            // Play sound
            if (wasActive) {
                world.playSound(null, user.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                        SoundSource.PLAYERS, 0.55f, 0.8f);
            } else {
                world.playSound(null, user.blockPosition(), ModSounds1201.NANO_SABER_POWERUP,
                        SoundSource.PLAYERS, 0.55f, 1.0f);
            }

            user.sendOverlayMessage(Component.translatable(isActive(stack) ? "message.ic2port.saber_on" : "message.ic2port.saber_off"));
        }

        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }

    @Override
    public void toggleItemMode(ServerPlayer player, ItemStack stack) {
        boolean next = !isActive(stack);
        if (next && charge(stack) < ENERGY_PER_HIT + TOGGLE_COST) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.saber_low_charge"));
            return;
        }
        setActive(stack, next);
        if (next) setCharge(stack, charge(stack) - TOGGLE_COST);
        com.ic2port.fabric.v26.util.World121.entityWorld(player).playSound(null, player.blockPosition(),
                next ? ModSounds1201.NANO_SABER_POWERUP : SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 0.8f, next ? 1.0f : 0.8f);
        player.sendOverlayMessage(Component.translatable(next ? "message.ic2port.saber_on" : "message.ic2port.saber_off"));
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel world, Entity entity, EquipmentSlot slot) {
        tickSaber121(stack, world, entity, slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND);
    }

    private void tickSaber121(ItemStack stack, Level world, Entity entity, boolean inHotbarSlot) {
        if (world.isClientSide() || !isActive(stack) || !(entity instanceof Player player)) return;
        boolean inHotbar = inHotbarSlot || player.getOffhandItem() == stack;
        if (!inHotbar) {
            var inv = player.getInventory();
            for (int i = 0; i < 9; i++) {
                if (inv.getItem(i) == stack) {
                    inHotbar = true;
                    break;
                }
            }
        }
        int period = inHotbar ? 16 : 64;
        if (world.getGameTime() % period != 0L) return;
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
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (isActive(stack) && charge(stack) >= ENERGY_PER_BLOCK) {
            return state.is(Blocks.COBWEB) ? 50.0f : 4.0f;
        }
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level world, BlockState state,
            BlockPos pos, LivingEntity miner) {
        if (!world.isClientSide() && isActive(stack) && state.getDestroySpeed(world, pos) != 0.0f) {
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



    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        onSaberHit(stack, target, attacker);
    }

    private void onSaberHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (com.ic2port.fabric.v26.util.World121.entityWorld(attacker).isClientSide() || !isActive(stack)) return;

        long stored = charge(stack);
        if (stored >= ENERGY_PER_HIT) {
            long next = stored - ENERGY_PER_HIT;
            setCharge(stack, next);
            if (next == 0) setActive(stack, false);
            boolean creativeTarget = target instanceof Player tp && tp.getAbilities().instabuild;
            Float preCooldown = PRE_ATTACK_COOLDOWN.get();
            boolean strongHit = !(attacker instanceof Player ap)
                    || (preCooldown != null ? preCooldown : ap.getAttackStrengthScale(0.5f)) >= 0.8f;
            if (!creativeTarget && strongHit) {
                // Drain charged Nano (48k EU) and Quantum (300k EU) armor pieces on active full-strength saber hit
                for (EquipmentSlot eq : new EquipmentSlot[]{
                        EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack armor = target.getItemBySlot(eq);
                    if (armor.getItem() instanceof ElectricArmorItem1201 ea) {
                        String aid = ea.spec().id();
                        long strip = aid.startsWith("quantum_") ? 300_000L
                                : (aid.startsWith("nano_") ? 48_000L : 0L);
                        if (strip > 0L) ChargeableItem1201.extract(armor, strip);
                    }
                }
            }
            com.ic2port.fabric.v26.util.World121.entityWorld(attacker).playSound(null, attacker.blockPosition(),
                    ModSounds1201.NANO_SABER_SWING,
                    SoundSource.PLAYERS, 0.7f, 1.0f);
        } else {
            setActive(stack, false);
            if (attacker instanceof Player player) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.saber_depleted"));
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
        return state.is(Blocks.COBWEB);
    }

    @Override
    public boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return isActive(oldStack) != isActive(newStack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return isActive(stack) ? 0x00FF00 : 0x4AA3FF;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isActive(stack);
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.charge", charge(stack), CAPACITY));
        tooltip.add(Component.translatable("tooltip.ic2port.tier", "HV"));
        tooltip.add(Component.translatable("tooltip.ic2port.saber_active",
                Component.translatable(isActive(stack) ? "message.ic2port.on" : "message.ic2port.off")));
    }
}
