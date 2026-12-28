package com.ic2port.fabric.v116.item;

import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropSpec;
import com.ic2port.core.crop.CropState;
import com.ic2port.fabric.v116.crop.CropBlockEntity1201;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import com.ic2port.fabric.v116.screen.CropnalyzerScreenHandler1201;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;

/**
 * Electric Cropnalyzer (100k EU, MV tier, 128 EU/t): scans planted crops and seed bags, persisting internal slots in NBT.
 */
public final class CropnalyzerItem1201 extends Item {
    public static final long CAPACITY = 100_000L;
    public static final int PLANTED_SCAN_EU = 100;

    public CropnalyzerItem1201(Settings settings) {
        super(settings.maxCount(1).maxDamage(-1));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient) {
            SimpleInventory inv = readInventory(stack);
            inv.addListener(sender -> writeInventory(stack, inv));
            user.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, playerInv, p) -> new CropnalyzerScreenHandler1201(
                            syncId, playerInv, inv, new ArrayPropertyDelegate(6), stack),
                    com.ic2port.fabric.v116.util.Text119.translatable("item.ic2port.cropnalyzer")));
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    public static SimpleInventory readInventory(ItemStack analyzer) {
        SimpleInventory inv = new SimpleInventory(2);
        NbtCompound nbt = analyzer.getTag();
        if (nbt == null || !nbt.contains("Items")) return inv;
        NbtList list = nbt.getList("Items", 10);
        int limit = Math.min(list.size(), 16);
        for (int i = 0; i < limit; i++) {
            NbtCompound entry = list.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < 2 && entry.contains("id")) {
                inv.setStack(slot, ItemStack.fromNbt(entry));
            }
        }
        return inv;
    }

    public static void writeInventory(ItemStack analyzer, SimpleInventory inv) {
        NbtList list = new NbtList();
        for (int i = 0; i < 2; i++) {
            ItemStack st = inv.getStack(i);
            if (!st.isEmpty()) {
                NbtCompound entry = new NbtCompound();
                entry.putByte("Slot", (byte) i);
                st.writeNbt(entry);
                list.add(entry);
            }
        }
        if (list.isEmpty()) {
            if (analyzer.getTag() != null) analyzer.getTag().remove("Items");
        } else {
            analyzer.getOrCreateTag().put("Items", list);
        }
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null) return ActionResult.PASS;
        BlockEntity be = context.getWorld().getBlockEntity(context.getBlockPos());
        if (!(be instanceof CropBlockEntity1201)) {
            return ActionResult.PASS;
        } CropBlockEntity1201 crop = (CropBlockEntity1201) (be); 
        if (context.getWorld().isClient) return ActionResult.SUCCESS;

        ItemStack stack = context.getStack();
        if (!crop.hasCrop()) {
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.empty"), true);
            return ActionResult.SUCCESS;
        }
        long hostEu = ChargeableItem1201.charge(stack);
        if (hostEu < PLANTED_SCAN_EU) {
            SimpleInventory inv = readInventory(stack);
            ItemStack bat = inv.getStack(1);
            long batEu = !bat.isEmpty() ? ChargeableItem1201.charge(bat) : 0L;
            if (hostEu + batEu < PLANTED_SCAN_EU) {
                player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.cropnalyzer_needs_eu", PLANTED_SCAN_EU), true);
                return ActionResult.FAIL;
            }
            long need = PLANTED_SCAN_EU;
            if (hostEu > 0) {
                long fromHost = Math.min(hostEu, need);
                ChargeableItem1201.extract(stack, fromHost);
                need -= fromHost;
            }
            if (need > 0 && !bat.isEmpty()) {
                ChargeableItem1201.extract(bat, need);
                inv.setStack(1, bat);
                writeInventory(stack, inv);
            }
        } else {
            ChargeableItem1201.extract(stack, PLANTED_SCAN_EU);
        }

        CropState state = crop.state();
        if (state.scanLevel() < 4) {
            state.setScanLevel(4);
            crop.markDirty();
            crop.syncState();
        }
        CropSpec spec = CropRegistry.find(state.cropId());

        // Display crop info in chat
        player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.header"), false);
        player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.species",
                spec != null ? com.ic2port.fabric.v116.util.Text119.translatable("crop.ic2port." + spec.id()) : com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.unknown")), false);
        player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.stage", state.growthStage(),
                spec != null ? String.valueOf(spec.maxGrowthStage()) : "?"), false);
        player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.growth", state.growth()), false);
        player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.gain", state.gain()), false);
        player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.resistance", state.resistance()), false);
        player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.nutrients", state.nutrients()), false);

        if (state.weedLevel() > 0) {
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.weed", state.weedLevel()), false);
        }

        if (state.isMature()) {
            player.sendMessage(com.ic2port.fabric.v116.util.Text119.translatable("message.ic2port.crop.mature"), false);
        }

        return ActionResult.SUCCESS;
    }

    public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) { return true; }
    public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) { return false; }

    public boolean isItemBarVisible(ItemStack stack) { return true; }
    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13L, ChargeableItem1201.charge(stack) * 13L / CAPACITY);
    }
    public int getItemBarColor(ItemStack stack) { return 0x4AA3FF; }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.charge", ChargeableItem1201.charge(stack), CAPACITY));
        tooltip.add(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.tier", "MV"));
    }
}
