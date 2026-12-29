package com.ic2port.fabric.v26.item;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.ModSounds1201;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.special.CableDecorationItem1201;

/** A portable energy storage item (battery, energy crystal, lapotron crystal). */
public class ChargeableItem1201 extends Item {
    private final long capacity;

    public ChargeableItem1201(Properties settings, long capacity) {
        super(settings);
        this.capacity = capacity;
    }

    public long capacity() { return capacity; }

    public static long charge(ItemStack stack) {
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
        return nbt == null ? 0 : Math.max(0, Math.min(capacityOf(stack), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        long clamped = Math.max(0, Math.min(capacityOf(stack), amount));
        if (clamped == 0L) {
            com.ic2port.fabric.v26.util.ItemNbt1206.remove(stack, "charge");
        } else {
            com.ic2port.fabric.v26.util.ItemNbt1206.putLong(stack, "charge", clamped);
        }
        if (stack.getItem() instanceof ElectricArmorItem1201 ea) {
            ea.syncArmorAttributes(stack);
        } else if (stack.getItem() instanceof NanoSaberItem1201) {
            NanoSaberItem1201.syncAttributes(stack);
        } else if (stack.getItem() instanceof ChainsawItem1201) {
            ChainsawItem1201.setCharge(stack, clamped);
        }
    }

    public static long insert(ItemStack stack, long amount) {
        if (amount <= 0) return 0;
        long capacity = capacityOf(stack);
        long stored = charge(stack);
        long accepted = Math.min(amount, capacity - stored);
        if (accepted > 0) setCharge(stack, stored + accepted);
        return accepted;
    }

    public static long extract(ItemStack stack, long amount) {
        if (amount <= 0) return 0;
        long stored = charge(stack);
        long taken = Math.min(amount, stored);
        if (taken > 0) setCharge(stack, stored - taken);
        return taken;
    }

    public static long capacityOf(ItemStack stack) {
        if (stack.getItem() instanceof ChargeableItem1201 item) return item.capacity;
        if (stack.getItem() instanceof ElectricToolItem1201 item) return item.spec().capacity();
        if (stack.getItem() instanceof ChainsawItem1201 item) return item.capacity();
        if (stack.getItem() instanceof ElectricHoeItem1201) return ElectricHoeItem1201.capacity();
        if (stack.getItem() instanceof MiningLaserItem1201) return MiningLaserItem1201.capacity();
        if (stack.getItem() instanceof NanoSaberItem1201) return NanoSaberItem1201.capacity();
        if (stack.getItem() instanceof ElectricWrenchItem1201 item) return item.capacity();
        if (stack.getItem() instanceof ElectricArmorItem1201 item) {
            return item.spec().energyCapacity() > 0L ? item.spec().energyCapacity()
                    : (ElectricArmorItem1201.isAttachedElectricJetpack(stack) ? 30_000L : 0L);
        }
        if (stack.getItem() instanceof CropnalyzerItem1201) return CropnalyzerItem1201.CAPACITY;
        if (stack.getItem() instanceof DiagnosticMeterItem1201 dm
                && dm.kind() == DiagnosticMeterItem1201.Kind.WIND_METER) {
            return DiagnosticMeterItem1201.WIND_METER_CAPACITY;
        }
        if (ElectricArmorItem1201.isAttachedElectricJetpack(stack)) return 30_000L;
        if (stack.getItem() instanceof CableDecorationItem1201 dec && dec.isElectric()) {
            return CableDecorationItem1201.OBSCURATOR_CAPACITY;
        }
        return 0;
    }

    public static VoltageTier tierOf(ItemStack stack) {
        if (stack.isEmpty()) return VoltageTier.LV;
        if (stack.getItem() instanceof ElectricToolItem1201 item) return item.spec().tier();
        if (stack.getItem() instanceof ChainsawItem1201 item) return item.tier();
        if (stack.getItem() instanceof MiningLaserItem1201) return VoltageTier.HV;
        if (stack.getItem() instanceof NanoSaberItem1201) return VoltageTier.HV;
        if (stack.getItem() instanceof CropnalyzerItem1201) return VoltageTier.MV;
        if (stack.getItem() instanceof DiagnosticMeterItem1201 dm
                && dm.kind() == DiagnosticMeterItem1201.Kind.WIND_METER) {
            return VoltageTier.LV;
        }
        if (stack.getItem() instanceof ElectricArmorItem1201 item) {
            return (item.spec().energyCapacity() == 0L && ElectricArmorItem1201.isAttachedElectricJetpack(stack))
                    ? VoltageTier.LV : item.spec().tier();
        }
        if (ElectricArmorItem1201.isAttachedElectricJetpack(stack)) return VoltageTier.LV;
        String itemPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if ("od_scanner".equals(itemPath)) return VoltageTier.LV;
        if ("advanced_scanner".equals(itemPath) || "ov_scanner".equals(itemPath)) return VoltageTier.MV;
        long cap = capacityOf(stack);
        if (cap >= 10_000_000L) return VoltageTier.EV;
        if (cap >= 1_000_000L) return VoltageTier.HV;
        if (cap >= 100_000L) return VoltageTier.MV;
        return VoltageTier.LV;
    }

    /**
     * Returns the fixed EU value of a consumable energy item (redstone dust, single-use battery,
     * energium dust) matching IC2 Experimental {@code ItemInfo.getEnergyValue}.
     */
    public static long consumableEnergyOf(ItemStack stack) {
        if (stack.isEmpty()) return 0L;
        if (stack.is(Items.REDSTONE)) return 800L;
        if (stack.getItem() instanceof SingleUseBatteryItem1201 su) return su.energy();
        Item energium = ModItems1201.byId("energium_dust");
        if (energium != null && stack.is(energium)) return 16_000L;
        return 0L;
    }

    /** True if the stack can go into a block/machine discharge slot (rechargeable or consumable EU item). */
    public static boolean isDischargeable(ItemStack stack) {
        return !stack.isEmpty() && (capacityOf(stack) > 0L || consumableEnergyOf(stack) > 0L);
    }

    /**
     * Discharges either a rechargeable electric item (bounded by {@code maxTransfer} and {@code room})
     * or consumes 1 item of redstone dust / single-use battery / energium dust into the buffer.
     */
    public static long discharge(ItemStack stack, long maxTransfer, long room, long bufferCapacity) {
        if (stack.isEmpty() || room <= 0L) return 0L;
        if (capacityOf(stack) > 0L) {
            return extract(stack, Math.min(Math.max(0L, maxTransfer), room));
        }
        long val = consumableEnergyOf(stack);
        if (val > 0L && (room >= val || (bufferCapacity > 0L && val >= bufferCapacity && val <= bufferCapacity * 2L && room >= (bufferCapacity + 1L) / 2L))) {
            stack.shrink(1);
            return Math.min(val, room);
        }
        return 0L;
    }

    /** Consumable single-use battery (1,200 EU in IC2 Experimental, stackable up to 16). */
    public static final class SingleUseBatteryItem1201 extends Item {
        private final long energy;

        public SingleUseBatteryItem1201(Properties settings, long energy) {
            super(settings);
            this.energy = energy;
        }

        public long energy() { return energy; }

        @Override public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
            ItemStack stack = user.getItemInHand(hand);
            if (world.isClientSide()) return com.ic2port.fabric.v26.util.Res121.success(stack);
            long remaining = energy;
            long sent = 0L;
            int sourceLevel = VoltageTier.LV.level();
            for (int i = 0; i < 9 && remaining > 0L; i++) {
                ItemStack target = user.getInventory().getItem(i);
                if (!canBatteryChargeTarget(target, stack, sourceLevel)) continue;
                long moved = insert(target, remaining);
                if (moved > 0L) {
                    remaining -= moved;
                    sent += moved;
                }
            }
            if (remaining > 0L && canBatteryChargeTarget(user.getOffhandItem(), stack, sourceLevel)) {
                long moved = insert(user.getOffhandItem(), remaining);
                if (moved > 0L) {
                    remaining -= moved;
                    sent += moved;
                }
            }
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                if (remaining <= 0L) break;
                ItemStack armor = user.getItemBySlot(slot);
                if (tierOf(armor).level() > sourceLevel) continue;
                long moved = insert(armor, remaining);
                if (moved > 0L) {
                    remaining -= moved;
                    sent += moved;
                }
            }
            if (sent > 0L) {
                if (!user.getAbilities().instabuild) stack.shrink(1);
                world.playSound(null, user.blockPosition(), ModSounds1201.BATTERY_USE, SoundSource.PLAYERS, 0.5f, 1.0f);
                return com.ic2port.fabric.v26.util.Res121.success(stack);
            }
            return com.ic2port.fabric.v26.util.Res121.pass(stack);
        }

        @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
            _out.accept(Component.translatable("tooltip.ic2port.single_use_energy", energy));
        }
    }

    /** Charging battery item that charges hotbar items when toggled active. */
    public static final class ChargingBatteryItem1201 extends ChargeableItem1201
            implements Ic2Packets1201.ModeSwitchableItem {
        private final long packetLimit;

        public ChargingBatteryItem1201(Properties settings, long capacity, long packetLimit) {
            super(settings, capacity);
            this.packetLimit = packetLimit;
        }

        public static int chargingMode(ItemStack stack) {
            if (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null) return 0;
            if (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("chargeMode")) {
                return Math.max(0, Math.min(2, com.ic2port.fabric.v26.util.Nbt121.getInt(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "chargeMode")));
            }
            return com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "chargingActive") ? 1 : 0;
        }

        public static boolean isChargingActive(ItemStack stack) {
            return chargingMode(stack) != 0;
        }

        @Override public void toggleItemMode(ServerPlayer player, ItemStack stack) {
            int next = (chargingMode(stack) + 1) % 3;
            com.ic2port.fabric.v26.util.ItemNbt1206.putInt(stack, "chargeMode", next);
            com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(stack, "chargingActive", next != 0);
            Component modeLabel = next == 0 ? Component.translatable("message.ic2port.off")
                    : next == 1 ? Component.translatable("message.ic2port.on")
                    : Component.translatable("message.ic2port.battery_mode_not_in_hand");
            player.sendOverlayMessage(Component.translatable("message.ic2port.battery_charging", modeLabel));
        }

        @Override public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel world, Entity entity,
                EquipmentSlot slot) {
            tickCharging121(stack, world, entity);
        }

        private void tickCharging121(ItemStack stack, Level world, Entity entity) {
            if (world.isClientSide() || !(entity instanceof Player player)) return;
            int mode = chargingMode(stack);
            if (mode == 0 || charge(stack) <= 0) return;
            int total = player.getInventory().getContainerSize();
            int sourceLevel = tierOf(stack).level();
            long budget = Math.min(packetLimit, charge(stack));
            ItemStack main = player.getMainHandItem();
            ItemStack off = player.getOffhandItem();
            for (int i = 0; i < total && budget > 0 && charge(stack) > 0; i++) {
                ItemStack target = player.getInventory().getItem(i);
                if (!canBatteryChargeTarget(target, stack, sourceLevel)) continue;
                if (mode == 2 && (target == main || target == off)) continue;
                long cap = capacityOf(target);
                if (cap <= 0 || charge(target) >= cap) continue;
                long send = Math.min(budget, Math.min(charge(stack), cap - charge(target)));
                if (send > 0) {
                    long accepted = insert(target, send);
                    extract(stack, accepted);
                    budget -= accepted;
                }
            }
        }

        @Override public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
            ItemStack stack = user.getItemInHand(hand);
            if (user.isShiftKeyDown()) {
                if (!world.isClientSide() && user instanceof ServerPlayer sp) {
                    toggleItemMode(sp, stack);
                }
                return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
            }
            return super.use(world, user, hand);
        }

        @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
            java.util.List<Component> _tmp = new java.util.ArrayList<>();
            addChargingTooltip121(stack, context, _tmp, type);
            _tmp.forEach(_out);
        }

        private void addChargingTooltip121(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
            addTooltip121_base(stack, context, tooltip, type);
            int mode = chargingMode(stack);
            Component modeLabel = mode == 0 ? Component.translatable("message.ic2port.off")
                    : mode == 1 ? Component.translatable("message.ic2port.on")
                    : Component.translatable("message.ic2port.battery_mode_not_in_hand");
            tooltip.add(Component.translatable("message.ic2port.battery_charging", modeLabel));
        }
    }

    @Override public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (capacity <= 0L) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        long avail = charge(stack);
        if (avail <= 0L) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        if (!world.isClientSide()) {
            long sent = 0L;
            int sourceLevel = tierOf(stack).level();
            long transferChunk = Math.max(1_000L, tierOf(stack).packetLimit() * 20L);
            for (int i = 0; i < 9 && avail > 0L; i++) {
                ItemStack target = user.getInventory().getItem(i);
                if (!canBatteryChargeTarget(target, stack, sourceLevel)) continue;
                long moved = insert(target, Math.min(transferChunk, avail));
                if (moved > 0L) {
                    extract(stack, moved);
                    avail -= moved;
                    sent += moved;
                }
            }
            if (avail > 0L && canBatteryChargeTarget(user.getOffhandItem(), stack, sourceLevel)) {
                long moved = insert(user.getOffhandItem(), Math.min(transferChunk, avail));
                if (moved > 0L) {
                    extract(stack, moved);
                    avail -= moved;
                    sent += moved;
                }
            }
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                if (avail <= 0L) break;
                ItemStack armor = user.getItemBySlot(slot);
                if (tierOf(armor).level() > sourceLevel) continue;
                long moved = insert(armor, Math.min(transferChunk, avail));
                if (moved > 0L) {
                    extract(stack, moved);
                    avail -= moved;
                    sent += moved;
                }
            }
            if (sent > 0L) {
                world.playSound(null, user.blockPosition(), ModSounds1201.BATTERY_USE, SoundSource.PLAYERS, 0.5f, 1.0f);
                return com.ic2port.fabric.v26.util.Res121.success(stack);
            }
        } else {
            return com.ic2port.fabric.v26.util.Res121.success(stack);
        }
        return com.ic2port.fabric.v26.util.Res121.pass(stack);
    }

    public static boolean canBatteryChargeTarget(ItemStack target, ItemStack source, int sourceLevel) {
        if (target.isEmpty() || target == source) return false;
        if (target.getItem() instanceof ChargeableItem1201
                && !(target.getItem() instanceof UtilityToolItem1201)
                && !(target.getItem() instanceof TreetapItem1201)) {
            return false;
        }
        return tierOf(target).level() <= sourceLevel;
    }

    @Override public boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override public boolean isBarVisible(ItemStack stack) { return capacity > 0L; }

    @Override public int getBarWidth(ItemStack stack) {
        return capacity <= 0L ? 0 : (int) Math.min(13L, charge(stack) * 13L / capacity);
    }

    @Override public int getBarColor(ItemStack stack) { return 0x4AA3FF; }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_base(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }

    protected void addTooltip121_base(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        if (capacity > 0L) {
            tooltip.add(Component.translatable("tooltip.ic2port.charge", charge(stack), capacity));
            tooltip.add(Component.translatable("tooltip.ic2port.tier", tierOf(stack).label()));
        }
    }
}
