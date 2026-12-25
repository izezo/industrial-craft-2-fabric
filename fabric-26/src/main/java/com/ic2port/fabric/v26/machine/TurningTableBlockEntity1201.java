package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.energy.KineticSourceProvider1201;
import com.ic2port.fabric.v26.inventory.SidedAccessPolicy1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.screen.LatheScreenHandler1201;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Turning Table (Lathe): consumes kU from an adjacent Kinetic Generator and carves
 * turning blanks down a 5-segment diameter profile into iron or bronze lathe shafts.
 */
public final class TurningTableBlockEntity1201 extends BlockEntity
        implements WorldlyContainer, MenuProvider, Ic2Packets1201.MachineActionHandler {
    public static final int BLANK_SLOT = 0;
    public static final int TOOL_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;
    public static final int SIZE = 3;
    public static final int ACTION_CARVE_SEGMENT = 1;
    public static final int ACTION_RESET_PROFILE = 2;
    public static final int ACTION_CYCLE_TARGET = 3;

    private static final int[] IRON_SHAFT_PATTERN = {5, 4, 3, 4, 5};
    private static final int[] BRONZE_SHAFT_PATTERN = {4, 3, 2, 3, 4};
    private static final int MAX_KINETIC = 2_000;
    private static final int[] SLOTS_SIDE = {0, 1, 2};

    private final ItemStack[] inventory = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    private final int[] profile = {5, 5, 5, 5, 5};
    private int kineticBuffer;
    private int targetRecipe;

    private final ContainerData properties = new ContainerData() {
        @Override public int get(int index) {
            if (index >= 0 && index < 5) return profile[index];
            if (index == 5) return kineticBuffer;
            if (index == 6) return targetRecipe;
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 7; }
    };

    public TurningTableBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.LATHE_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, TurningTableBlockEntity1201 lathe) {
        if (world.isClientSide()) return;
        if (lathe.kineticBuffer < MAX_KINETIC) {
            int pulled = KineticSourceProvider1201.pullAdjacentKinetic(world, pos, Math.min(200, MAX_KINETIC - lathe.kineticBuffer));
            if (pulled > 0) {
                lathe.kineticBuffer += pulled;
                lathe.setChanged();
            }
        }
        if (!lathe.inventory[BLANK_SLOT].isEmpty() && isBlankItem(lathe.inventory[BLANK_SLOT])) {
            lathe.checkCompletion();
        }
    }

    public int[] profile() { return profile.clone(); }
    public int kineticBuffer() { return kineticBuffer; }
    public void addKinetic(int amount) {
        kineticBuffer = Math.min(MAX_KINETIC, Math.max(0, kineticBuffer + amount));
        setChanged();
    }

    @Override
    public void handleMachineAction(ServerPlayer player, int actionId, int arg) {
        if (actionId == ACTION_CARVE_SEGMENT && arg >= 0 && arg < 5) {
            carveSegment(arg);
        } else if (actionId == ACTION_RESET_PROFILE) {
            Arrays.fill(profile, 5);
            setChanged();
        } else if (actionId == ACTION_CYCLE_TARGET) {
            targetRecipe = (targetRecipe + 1) % 2;
            setChanged();
        }
    }

    public static boolean isBlankItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return "turning_blank".equals(path) || "iron_turning_blank".equals(path);
    }

    public static boolean isLatheTool(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return "lathing_tool".equals(path) || "lathe_tool".equals(path)
                || "forge_hammer".equals(path) || "cutter".equals(path)
                || "electric_cutter".equals(path);
    }

    public boolean carveSegment(int segment) {
        if (segment < 0 || segment >= 5) return false;
        ItemStack blank = inventory[BLANK_SLOT];
        String blankPath = BuiltInRegistries.ITEM.getKey(blank.getItem()).getPath();
        if (targetRecipe == 1 && "iron_turning_blank".equals(blankPath)) {
            return false;
        }
        if (!isBlankItem(blank) || !isLatheTool(inventory[TOOL_SLOT])) {
            return false;
        }
        ItemStack tool = inventory[TOOL_SLOT];
        if ("electric_cutter".equals(BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath())
                && ChargeableItem1201.charge(tool) < 100L) {
            return false;
        }
        if (kineticBuffer < 100 || profile[segment] <= 1) return false;
        kineticBuffer -= 100;
        profile[segment]--;
        checkCompletion();
        setChanged();
        return true;
    }

    private void checkCompletion() {
        ItemStack tool = inventory[TOOL_SLOT];
        if (!isLatheTool(tool)) return;
        String blankPath = BuiltInRegistries.ITEM.getKey(inventory[BLANK_SLOT].getItem()).getPath();
        String outId = null;
        if (targetRecipe == 0 && Arrays.equals(profile, IRON_SHAFT_PATTERN)) {
            outId = "iron_shaft";
        } else if (targetRecipe == 1 && !"iron_turning_blank".equals(blankPath)
                && Arrays.equals(profile, BRONZE_SHAFT_PATTERN)) {
            outId = "bronze_shaft";
        }
        if (outId == null) return;
        String toolPath = BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath();
        boolean isElecCutter = "electric_cutter".equals(toolPath);
        if (isElecCutter && ChargeableItem1201.charge(tool) < 100L) return;
        Item outItem = ModItems1201.byId(outId);
        if (outItem == null) outItem = ModItems1201.byId("lathe_" + outId);
        ItemStack result = new ItemStack(outItem);
        if (!canAcceptOutput(result)) return;
        inventory[BLANK_SLOT].shrink(1);
        if (inventory[BLANK_SLOT].isEmpty()) inventory[BLANK_SLOT] = ItemStack.EMPTY;
        if (inventory[OUTPUT_SLOT].isEmpty()) {
            inventory[OUTPUT_SLOT] = result;
        } else {
            inventory[OUTPUT_SLOT].grow(1);
        }
        if (isElecCutter) {
            ChargeableItem1201.extract(tool, 100L);
        } else if (!tool.isEmpty() && tool.isDamageableItem()) {
            if (tool.getDamageValue() + 1 >= tool.getMaxDamage()) {
                inventory[TOOL_SLOT] = ItemStack.EMPTY;
            } else {
                tool.setDamageValue(tool.getDamageValue() + 1);
            }
        }
        Arrays.fill(profile, 5);
        setChanged();
    }

    private boolean canAcceptOutput(ItemStack stack) {
        ItemStack out = inventory[OUTPUT_SLOT];
        if (out.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(out, stack) && out.getCount() < out.getMaxStackSize();
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putInt("kinetic", kineticBuffer);
        nbt.putInt("target", targetRecipe);
        nbt.putIntArray("profile", profile);
        ListTag items = new ListTag();
        for (int i = 0; i < SIZE; i++) {
            CompoundTag entry = new CompoundTag();
            entry.putByte("Slot", (byte) i);
            if (!inventory[i].isEmpty()) com.ic2port.fabric.v26.util.ItemNbt1206.encodeItemInto(inventory[i], entry);
            items.add(entry);
        }
        nbt.put("Items", items);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {kineticBuffer = Math.max(0, Math.min(MAX_KINETIC, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "kinetic")));
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {kineticBuffer = Math.max(0, Math.min(MAX_KINETIC, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "kinetic")));*///? }
        targetRecipe = Math.max(0, Math.min(1, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "target")));
        int[] saved = com.ic2port.fabric.v26.util.Nbt121.getIntArray(nbt, "profile");
        for (int i = 0; i < 5; i++) {
            profile[i] = i < saved.length ? Math.max(1, Math.min(5, saved[i])) : 5;
        }
        Arrays.fill(inventory, ItemStack.EMPTY);
        ListTag items = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "Items", 10);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(items, i);
            int slot = com.ic2port.fabric.v26.util.Nbt121.getByte(entry, "Slot") & 255;
            if (slot < SIZE && entry.contains("id")) inventory[slot] = com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, entry);
        }
    }

    @Override public Component getDisplayName() { return Component.translatable("block.ic2port.lathe"); }

    @Override public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player player) {
        return new LatheScreenHandler1201(syncId, inv, this, properties, this);
    }

    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() {
        for (ItemStack s : inventory) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getItem(int slot) { return slot >= 0 && slot < SIZE ? inventory[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || inventory[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack out = inventory[slot].split(amount);
        if (inventory[slot].isEmpty()) {
            inventory[slot] = ItemStack.EMPTY;
            if (slot == BLANK_SLOT) Arrays.fill(profile, 5);
        }
        setChanged();
        return out;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack out = inventory[slot];
        inventory[slot] = ItemStack.EMPTY;
        if (slot == BLANK_SLOT) Arrays.fill(profile, 5);
        setChanged();
        return out;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        if (slot == BLANK_SLOT && (stack.isEmpty() || !inventory[BLANK_SLOT].is(stack.getItem()))) {
            Arrays.fill(profile, 5);
        }
        inventory[slot] = stack;
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }
    @Override public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }
    @Override public void clearContent() { Arrays.fill(inventory, ItemStack.EMPTY); setChanged(); }
    @Override public int[] getSlotsForFace(Direction side) {
        if (side == null) return new int[0];
        return side == Direction.DOWN ? new int[]{OUTPUT_SLOT} : SLOTS_SIDE;
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == BLANK_SLOT) return isBlankItem(stack);
        return slot == TOOL_SLOT && isLatheTool(stack);
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (side == null || side == Direction.DOWN) return false;
        if (slot == BLANK_SLOT) return isBlankItem(stack);
        return slot == TOOL_SLOT && isLatheTool(stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != null && slot == OUTPUT_SLOT;
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            net.minecraft.world.Containers.dropContents(level, pos, this); clearContent();
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
