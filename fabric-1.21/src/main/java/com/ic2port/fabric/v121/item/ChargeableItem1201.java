package com.ic2port.fabric.v121.item;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.ModSounds1201;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import com.ic2port.fabric.v121.special.CableDecorationItem1201;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;

/** A portable energy storage item (battery, energy crystal, lapotron crystal). */
public class ChargeableItem1201 extends Item {
    private final long capacity;

    public ChargeableItem1201(Settings settings, long capacity) {
        super(settings);
        this.capacity = capacity;
    }

    public long capacity() { return capacity; }

    public static long charge(ItemStack stack) {
        NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
        return nbt == null ? 0 : Math.max(0, Math.min(capacityOf(stack), com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        long clamped = Math.max(0, Math.min(capacityOf(stack), amount));
        if (clamped == 0L) {
            com.ic2port.fabric.v121.util.ItemNbt1206.remove(stack, "charge");
        } else {
            com.ic2port.fabric.v121.util.ItemNbt1206.putLong(stack, "charge", clamped);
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
        String itemPath = Registries.ITEM.getId(stack.getItem()).getPath();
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
        if (stack.isOf(Items.REDSTONE)) return 800L;
        if (stack.getItem() instanceof SingleUseBatteryItem1201 su) return su.energy();
        Item energium = ModItems1201.byId("energium_dust");
        if (energium != null && stack.isOf(energium)) return 16_000L;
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
            stack.decrement(1);
            return Math.min(val, room);
        }
        return 0L;
    }

    /** Consumable single-use battery (1,200 EU in IC2 Experimental, stackable up to 16). */
    public static final class SingleUseBatteryItem1201 extends Item {
        private final long energy;

        public SingleUseBatteryItem1201(Settings settings, long energy) {
            super(settings);
            this.energy = energy;
        }

        public long energy() { return energy; }

        @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (world.isClient) return TypedActionResult.success(stack);
            long remaining = energy;
            long sent = 0L;
            int sourceLevel = VoltageTier.LV.level();
            for (int i = 0; i < 9 && remaining > 0L; i++) {
                ItemStack target = user.getInventory().getStack(i);
                if (!canBatteryChargeTarget(target, stack, sourceLevel)) continue;
                long moved = insert(target, remaining);
                if (moved > 0L) {
                    remaining -= moved;
                    sent += moved;
                }
            }
            if (remaining > 0L && canBatteryChargeTarget(user.getOffHandStack(), stack, sourceLevel)) {
                long moved = insert(user.getOffHandStack(), remaining);
                if (moved > 0L) {
                    remaining -= moved;
                    sent += moved;
                }
            }
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                if (remaining <= 0L) break;
                ItemStack armor = user.getEquippedStack(slot);
                if (tierOf(armor).level() > sourceLevel) continue;
                long moved = insert(armor, remaining);
                if (moved > 0L) {
                    remaining -= moved;
                    sent += moved;
                }
            }
            if (sent > 0L) {
                if (!user.getAbilities().creativeMode) stack.decrement(1);
                world.playSound(null, user.getBlockPos(), ModSounds1201.BATTERY_USE, SoundCategory.PLAYERS, 0.5f, 1.0f);
                return TypedActionResult.success(stack);
            }
            return TypedActionResult.pass(stack);
        }

        //? if <1.21.5 {
        @Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
            tooltip.add(Text.translatable("tooltip.ic2port.single_use_energy", energy));
        }
        //? } else {
        /*@Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent _td, java.util.function.Consumer<Text> _out, net.minecraft.item.tooltip.TooltipType type) {
            _out.accept(Text.translatable("tooltip.ic2port.single_use_energy", energy));
        }*/
        //? }
    }

    /** Charging battery item that charges hotbar items when toggled active. */
    public static final class ChargingBatteryItem1201 extends ChargeableItem1201
            implements Ic2Packets1201.ModeSwitchableItem {
        private final long packetLimit;

        public ChargingBatteryItem1201(Settings settings, long capacity, long packetLimit) {
            super(settings, capacity);
            this.packetLimit = packetLimit;
        }

        public static int chargingMode(ItemStack stack) {
            if (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null) return 0;
            if (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("chargeMode")) {
                return Math.max(0, Math.min(2, com.ic2port.fabric.v121.util.Nbt121.getInt(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "chargeMode")));
            }
            return com.ic2port.fabric.v121.util.Nbt121.getBoolean(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "chargingActive") ? 1 : 0;
        }

        public static boolean isChargingActive(ItemStack stack) {
            return chargingMode(stack) != 0;
        }

        @Override public void toggleItemMode(ServerPlayerEntity player, ItemStack stack) {
            int next = (chargingMode(stack) + 1) % 3;
            com.ic2port.fabric.v121.util.ItemNbt1206.putInt(stack, "chargeMode", next);
            com.ic2port.fabric.v121.util.ItemNbt1206.putBoolean(stack, "chargingActive", next != 0);
            Text modeLabel = next == 0 ? Text.translatable("message.ic2port.off")
                    : next == 1 ? Text.translatable("message.ic2port.on")
                    : Text.translatable("message.ic2port.battery_mode_not_in_hand");
            player.sendMessage(Text.translatable("message.ic2port.battery_charging", modeLabel), true);
        }

        //? if <1.21.5 {
        @Override public void inventoryTick(ItemStack stack, World world, Entity entity,
                int slot, boolean selected) {
            tickCharging121(stack, world, entity);
        }
        //? } else {
        /*@Override public void inventoryTick(ItemStack stack, net.minecraft.server.world.ServerWorld world, Entity entity,
                EquipmentSlot slot) {
            tickCharging121(stack, world, entity);
        }*/
        //? }

        private void tickCharging121(ItemStack stack, World world, Entity entity) {
            if (world.isClient || !(entity instanceof PlayerEntity player)) return;
            int mode = chargingMode(stack);
            if (mode == 0 || charge(stack) <= 0) return;
            int total = player.getInventory().size();
            int sourceLevel = tierOf(stack).level();
            long budget = Math.min(packetLimit, charge(stack));
            ItemStack main = player.getMainHandStack();
            ItemStack off = player.getOffHandStack();
            for (int i = 0; i < total && budget > 0 && charge(stack) > 0; i++) {
                ItemStack target = player.getInventory().getStack(i);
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

        @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (user.isSneaking()) {
                if (!world.isClient && user instanceof ServerPlayerEntity sp) {
                    toggleItemMode(sp, stack);
                }
                return TypedActionResult.success(stack, world.isClient);
            }
            return super.use(world, user, hand);
        }

        //? if <1.21.5 {
        @Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
            addChargingTooltip121(stack, context, tooltip, type);
        }
        //? } else {
        /*@Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent _td, java.util.function.Consumer<Text> _out, net.minecraft.item.tooltip.TooltipType type) {
            java.util.List<Text> _tmp = new java.util.ArrayList<>();
            addChargingTooltip121(stack, context, _tmp, type);
            _tmp.forEach(_out);
        }*/
        //? }

        private void addChargingTooltip121(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
            addTooltip121_base(stack, context, tooltip, type);
            int mode = chargingMode(stack);
            Text modeLabel = mode == 0 ? Text.translatable("message.ic2port.off")
                    : mode == 1 ? Text.translatable("message.ic2port.on")
                    : Text.translatable("message.ic2port.battery_mode_not_in_hand");
            tooltip.add(Text.translatable("message.ic2port.battery_charging", modeLabel));
        }
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (capacity <= 0L) return TypedActionResult.pass(stack);
        long avail = charge(stack);
        if (avail <= 0L) return TypedActionResult.pass(stack);
        if (!world.isClient) {
            long sent = 0L;
            int sourceLevel = tierOf(stack).level();
            long transferChunk = Math.max(1_000L, tierOf(stack).packetLimit() * 20L);
            for (int i = 0; i < 9 && avail > 0L; i++) {
                ItemStack target = user.getInventory().getStack(i);
                if (!canBatteryChargeTarget(target, stack, sourceLevel)) continue;
                long moved = insert(target, Math.min(transferChunk, avail));
                if (moved > 0L) {
                    extract(stack, moved);
                    avail -= moved;
                    sent += moved;
                }
            }
            if (avail > 0L && canBatteryChargeTarget(user.getOffHandStack(), stack, sourceLevel)) {
                long moved = insert(user.getOffHandStack(), Math.min(transferChunk, avail));
                if (moved > 0L) {
                    extract(stack, moved);
                    avail -= moved;
                    sent += moved;
                }
            }
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                if (avail <= 0L) break;
                ItemStack armor = user.getEquippedStack(slot);
                if (tierOf(armor).level() > sourceLevel) continue;
                long moved = insert(armor, Math.min(transferChunk, avail));
                if (moved > 0L) {
                    extract(stack, moved);
                    avail -= moved;
                    sent += moved;
                }
            }
            if (sent > 0L) {
                world.playSound(null, user.getBlockPos(), ModSounds1201.BATTERY_USE, SoundCategory.PLAYERS, 0.5f, 1.0f);
                return TypedActionResult.success(stack);
            }
        } else {
            return TypedActionResult.success(stack);
        }
        return TypedActionResult.pass(stack);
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

    @Override public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override public boolean isItemBarVisible(ItemStack stack) { return capacity > 0L; }

    @Override public int getItemBarStep(ItemStack stack) {
        return capacity <= 0L ? 0 : (int) Math.min(13L, charge(stack) * 13L / capacity);
    }

    @Override public int getItemBarColor(ItemStack stack) { return 0x4AA3FF; }

    //? if <1.21.5 {
    @Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        addTooltip121_base(stack, context, tooltip, type);
    }
    //? } else {
    /*@Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent _td, java.util.function.Consumer<Text> _out, net.minecraft.item.tooltip.TooltipType type) {
        java.util.List<Text> _tmp = new java.util.ArrayList<>();
        addTooltip121_base(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }*/
    //? }

    protected void addTooltip121_base(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        if (capacity > 0L) {
            tooltip.add(Text.translatable("tooltip.ic2port.charge", charge(stack), capacity));
            tooltip.add(Text.translatable("tooltip.ic2port.tier", tierOf(stack).label()));
        }
    }
}
