package com.ic2port.fabric.v26.item;

import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropSpec;
import com.ic2port.core.crop.CropState;
import com.ic2port.fabric.v26.crop.CropBlockEntity1201;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.ic2port.fabric.v26.screen.CropnalyzerScreenHandler1201;

/**
 * Electric Cropnalyzer (100k EU, MV tier, 128 EU/t): scans planted crops and seed bags, persisting internal slots in NBT.
 */
public final class CropnalyzerItem1201 extends Item {
    public static final long CAPACITY = 100_000L;
    public static final int PLANTED_SCAN_EU = 100;

    public CropnalyzerItem1201(Properties settings) {
        super(settings.stacksTo(1));
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide()) {
            SimpleContainer inv = readInventory(stack, true);
            user.openMenu(new SimpleMenuProvider(
                    (syncId, playerInv, p) -> new CropnalyzerScreenHandler1201(
                            syncId, playerInv, inv, new SimpleContainerData(6), stack),
                    Component.translatable("item.ic2port.cropnalyzer")));
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }

    public static SimpleContainer readInventory(ItemStack analyzer) {
        return readInventory(analyzer, false);
    }

    private static SimpleContainer readInventory(ItemStack analyzer, boolean autoSave) {
        SimpleContainer inv = autoSave
                ? new SimpleContainer(2) {
                    @Override public void setChanged() {
                        super.setChanged();
                        writeInventory(analyzer, this);
                    }
                }
                : new SimpleContainer(2);
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(analyzer);
        if (nbt == null || !nbt.contains("Items")) return inv;
        ListTag list = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "Items", 10);
        int limit = Math.min(list.size(), 16);
        for (int i = 0; i < limit; i++) {
            CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i);
            int slot = com.ic2port.fabric.v26.util.Nbt121.getByte(entry, "Slot") & 255;
            if (slot < 2 && entry.contains("id")) {
                inv.setItem(slot, com.ic2port.fabric.v26.util.ItemNbt1206.decodeItem(entry));
            }
        }
        return inv;
    }

    public static void writeInventory(ItemStack analyzer, SimpleContainer inv) {
        ListTag list = new ListTag();
        for (int i = 0; i < 2; i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                com.ic2port.fabric.v26.util.ItemNbt1206.encodeItemInto(st, entry);
                list.add(entry);
            }
        }
        if (list.isEmpty()) {
            com.ic2port.fabric.v26.util.ItemNbt1206.remove(analyzer, "Items");
        } else {
            com.ic2port.fabric.v26.util.ItemNbt1206.put(analyzer, "Items", list);
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        BlockEntity be = context.getLevel().getBlockEntity(context.getClickedPos());
        if (!(be instanceof CropBlockEntity1201 crop)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;

        ItemStack stack = context.getItemInHand();
        if (!crop.hasCrop()) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.crop.empty"));
            return InteractionResult.SUCCESS;
        }
        long hostEu = ChargeableItem1201.charge(stack);
        if (hostEu < PLANTED_SCAN_EU) {
            SimpleContainer inv = readInventory(stack);
            ItemStack bat = inv.getItem(1);
            long batEu = !bat.isEmpty() ? ChargeableItem1201.charge(bat) : 0L;
            if (hostEu + batEu < PLANTED_SCAN_EU) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.cropnalyzer_needs_eu", PLANTED_SCAN_EU));
                return InteractionResult.FAIL;
            }
            long need = PLANTED_SCAN_EU;
            if (hostEu > 0) {
                long fromHost = Math.min(hostEu, need);
                ChargeableItem1201.extract(stack, fromHost);
                need -= fromHost;
            }
            if (need > 0 && !bat.isEmpty()) {
                ChargeableItem1201.extract(bat, need);
                inv.setItem(1, bat);
                writeInventory(stack, inv);
            }
        } else {
            ChargeableItem1201.extract(stack, PLANTED_SCAN_EU);
        }

        CropState state = crop.state();
        if (state.scanLevel() < 4) {
            state.setScanLevel(4);
            crop.setChanged();
            crop.syncState();
        }
        CropSpec spec = CropRegistry.find(state.cropId());

        // Display crop info in chat
        player.sendSystemMessage(Component.translatable("message.ic2port.crop.header"));
        player.sendSystemMessage(Component.translatable("message.ic2port.crop.species",
                spec != null ? Component.translatable("crop.ic2port." + spec.id()) : Component.translatable("screen.ic2port.unknown")));
        player.sendSystemMessage(Component.translatable("message.ic2port.crop.stage", state.growthStage(),
                spec != null ? String.valueOf(spec.maxGrowthStage()) : "?"));
        player.sendSystemMessage(Component.translatable("message.ic2port.crop.growth", state.growth()));
        player.sendSystemMessage(Component.translatable("message.ic2port.crop.gain", state.gain()));
        player.sendSystemMessage(Component.translatable("message.ic2port.crop.resistance", state.resistance()));
        player.sendSystemMessage(Component.translatable("message.ic2port.crop.nutrients", state.nutrients()));

        if (state.weedLevel() > 0) {
            player.sendSystemMessage(Component.translatable("message.ic2port.crop.weed", state.weedLevel()));
        }

        if (state.isMature()) {
            player.sendSystemMessage(Component.translatable("message.ic2port.crop.mature"));
        }

        return InteractionResult.SUCCESS;
    }

    @Override public boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) { return true; }
    @Override public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) { return false; }

    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarWidth(ItemStack stack) {
        return (int) Math.min(13L, ChargeableItem1201.charge(stack) * 13L / CAPACITY);
    }
    @Override public int getBarColor(ItemStack stack) { return 0x4AA3FF; }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        tooltip.add(Component.translatable("tooltip.ic2port.charge", ChargeableItem1201.charge(stack), CAPACITY));
        tooltip.add(Component.translatable("tooltip.ic2port.tier", "MV"));
    }
}
