package com.ic2port.fabric.v121.machine;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.energy.KineticSourceProvider1201;
import com.ic2port.fabric.v121.inventory.SidedAccessPolicy1201;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import com.ic2port.fabric.v121.screen.LatheScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.Arrays;
import net.minecraft.item.Item;

/**
 * Turning Table (Lathe): consumes kU from an adjacent Kinetic Generator and carves
 * turning blanks down a 5-segment diameter profile into iron or bronze lathe shafts.
 */
public final class TurningTableBlockEntity1201 extends BlockEntity
        implements SidedInventory, NamedScreenHandlerFactory, Ic2Packets1201.MachineActionHandler {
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

    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override public int get(int index) {
            if (index >= 0 && index < 5) return profile[index];
            if (index == 5) return kineticBuffer;
            if (index == 6) return targetRecipe;
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int size() { return 7; }
    };

    public TurningTableBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.LATHE_ENTITY, pos, state);
    }

    public static void tick(World world, BlockPos pos, BlockState state, TurningTableBlockEntity1201 lathe) {
        if (world.isClient) return;
        if (lathe.kineticBuffer < MAX_KINETIC) {
            int pulled = KineticSourceProvider1201.pullAdjacentKinetic(world, pos, Math.min(200, MAX_KINETIC - lathe.kineticBuffer));
            if (pulled > 0) {
                lathe.kineticBuffer += pulled;
                lathe.markDirty();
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
        markDirty();
    }

    @Override
    public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        if (actionId == ACTION_CARVE_SEGMENT && arg >= 0 && arg < 5) {
            carveSegment(arg);
        } else if (actionId == ACTION_RESET_PROFILE) {
            Arrays.fill(profile, 5);
            markDirty();
        } else if (actionId == ACTION_CYCLE_TARGET) {
            targetRecipe = (targetRecipe + 1) % 2;
            markDirty();
        }
    }

    public static boolean isBlankItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = Registries.ITEM.getId(stack.getItem()).getPath();
        return "turning_blank".equals(path) || "iron_turning_blank".equals(path);
    }

    public static boolean isLatheTool(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = Registries.ITEM.getId(stack.getItem()).getPath();
        return "lathing_tool".equals(path) || "lathe_tool".equals(path)
                || "forge_hammer".equals(path) || "cutter".equals(path)
                || "electric_cutter".equals(path);
    }

    public boolean carveSegment(int segment) {
        if (segment < 0 || segment >= 5) return false;
        ItemStack blank = inventory[BLANK_SLOT];
        String blankPath = Registries.ITEM.getId(blank.getItem()).getPath();
        if (targetRecipe == 1 && "iron_turning_blank".equals(blankPath)) {
            return false;
        }
        if (!isBlankItem(blank) || !isLatheTool(inventory[TOOL_SLOT])) {
            return false;
        }
        ItemStack tool = inventory[TOOL_SLOT];
        if ("electric_cutter".equals(Registries.ITEM.getId(tool.getItem()).getPath())
                && ChargeableItem1201.charge(tool) < 100L) {
            return false;
        }
        if (kineticBuffer < 100 || profile[segment] <= 1) return false;
        kineticBuffer -= 100;
        profile[segment]--;
        checkCompletion();
        markDirty();
        return true;
    }

    private void checkCompletion() {
        ItemStack tool = inventory[TOOL_SLOT];
        if (!isLatheTool(tool)) return;
        String blankPath = Registries.ITEM.getId(inventory[BLANK_SLOT].getItem()).getPath();
        String outId = null;
        if (targetRecipe == 0 && Arrays.equals(profile, IRON_SHAFT_PATTERN)) {
            outId = "iron_shaft";
        } else if (targetRecipe == 1 && !"iron_turning_blank".equals(blankPath)
                && Arrays.equals(profile, BRONZE_SHAFT_PATTERN)) {
            outId = "bronze_shaft";
        }
        if (outId == null) return;
        String toolPath = Registries.ITEM.getId(tool.getItem()).getPath();
        boolean isElecCutter = "electric_cutter".equals(toolPath);
        if (isElecCutter && ChargeableItem1201.charge(tool) < 100L) return;
        Item outItem = ModItems1201.byId(outId);
        if (outItem == null) outItem = ModItems1201.byId("lathe_" + outId);
        ItemStack result = new ItemStack(outItem);
        if (!canAcceptOutput(result)) return;
        inventory[BLANK_SLOT].decrement(1);
        if (inventory[BLANK_SLOT].isEmpty()) inventory[BLANK_SLOT] = ItemStack.EMPTY;
        if (inventory[OUTPUT_SLOT].isEmpty()) {
            inventory[OUTPUT_SLOT] = result;
        } else {
            inventory[OUTPUT_SLOT].increment(1);
        }
        if (isElecCutter) {
            ChargeableItem1201.extract(tool, 100L);
        } else if (!tool.isEmpty() && tool.isDamageable()) {
            if (world instanceof net.minecraft.server.world.ServerWorld sw) {
                tool.damage(1, sw, null, item -> inventory[TOOL_SLOT] = ItemStack.EMPTY);
            }
        }
        Arrays.fill(profile, 5);
        markDirty();
    }

    private boolean canAcceptOutput(ItemStack stack) {
        ItemStack out = inventory[OUTPUT_SLOT];
        if (out.isEmpty()) return true;
        return ItemStack.areItemsAndComponentsEqual(out, stack) && out.getCount() < out.getMaxCount();
    }

    //? if <1.21.6 {
    @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        writeIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void writeData(net.minecraft.storage.WriteView view) {
        super.writeData(view);
        NbtCompound _ic2Nbt = new NbtCompound();
        writeIc2Nbt(_ic2Nbt, getWorld() != null ? getWorld().getRegistryManager() : com.ic2port.fabric.v121.util.ItemNbt1206.registries());
        com.ic2port.fabric.v121.util.View121.putAll(view, _ic2Nbt);
    }*/
    //? }
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putInt("kinetic", kineticBuffer);
        nbt.putInt("target", targetRecipe);
        nbt.putIntArray("profile", profile);
        NbtList items = new NbtList();
        for (int i = 0; i < SIZE; i++) {
            NbtCompound entry = new NbtCompound();
            entry.putByte("Slot", (byte) i);
            if (!inventory[i].isEmpty()) com.ic2port.fabric.v121.util.ItemNbt1206.encodeItemInto(inventory[i], entry);
            items.add(entry);
        }
        nbt.put("Items", items);
    }

    //? if <1.21.6 {
    @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        readIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void readData(net.minecraft.storage.ReadView view) {
        super.readData(view);
        readIc2Nbt(com.ic2port.fabric.v121.util.View121.toNbt(view), view.getRegistries());
    }*/
    //? }
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {kineticBuffer = Math.max(0, Math.min(MAX_KINETIC, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "kinetic")));
        targetRecipe = Math.max(0, Math.min(1, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "target")));
        int[] saved = com.ic2port.fabric.v121.util.Nbt121.getIntArray(nbt, "profile");
        for (int i = 0; i < 5; i++) {
            profile[i] = i < saved.length ? Math.max(1, Math.min(5, saved[i])) : 5;
        }
        Arrays.fill(inventory, ItemStack.EMPTY);
        NbtList items = com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "Items", 10);
        for (int i = 0; i < items.size(); i++) {
            NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(items, i);
            int slot = com.ic2port.fabric.v121.util.Nbt121.getByte(entry, "Slot") & 255;
            if (slot < SIZE && entry.contains("id")) inventory[slot] = com.ic2port.fabric.v121.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, entry);
        }
    }

    @Override public Text getDisplayName() { return Text.translatable("block.ic2port.lathe"); }

    @Override public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity player) {
        return new LatheScreenHandler1201(syncId, inv, this, properties, this);
    }

    @Override public int size() { return SIZE; }
    @Override public boolean isEmpty() {
        for (ItemStack s : inventory) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getStack(int slot) { return slot >= 0 && slot < SIZE ? inventory[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || inventory[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack out = inventory[slot].split(amount);
        if (inventory[slot].isEmpty()) {
            inventory[slot] = ItemStack.EMPTY;
            if (slot == BLANK_SLOT) Arrays.fill(profile, 5);
        }
        markDirty();
        return out;
    }
    @Override public ItemStack removeStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack out = inventory[slot];
        inventory[slot] = ItemStack.EMPTY;
        if (slot == BLANK_SLOT) Arrays.fill(profile, 5);
        markDirty();
        return out;
    }
    @Override public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        if (slot == BLANK_SLOT && (stack.isEmpty() || !inventory[BLANK_SLOT].isOf(stack.getItem()))) {
            Arrays.fill(profile, 5);
        }
        inventory[slot] = stack;
        if (!stack.isEmpty() && stack.getCount() > getMaxCountPerStack()) stack.setCount(getMaxCountPerStack());
        markDirty();
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && com.ic2port.fabric.v121.util.World121.entityWorld(player) == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public void clear() { Arrays.fill(inventory, ItemStack.EMPTY); markDirty(); }
    @Override public int[] getAvailableSlots(Direction side) {
        if (side == null) return new int[0];
        return side == Direction.DOWN ? new int[]{OUTPUT_SLOT} : SLOTS_SIDE;
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (slot == BLANK_SLOT) return isBlankItem(stack);
        return slot == TOOL_SLOT && isLatheTool(stack);
    }

    @Override public boolean canInsert(int slot, ItemStack stack, Direction side) {
        if (side == null || side == Direction.DOWN) return false;
        if (slot == BLANK_SLOT) return isBlankItem(stack);
        return slot == TOOL_SLOT && isLatheTool(stack);
    }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side != null && slot == OUTPUT_SLOT;
    }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            net.minecraft.util.ItemScatterer.spawn(world, pos, this); clear();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
