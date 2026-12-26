package com.ic2port.fabric.v116.machine;

import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.ModItems1201;
import com.ic2port.fabric.v116.energy.KineticSourceProvider1201;
import com.ic2port.fabric.v116.inventory.SidedAccessPolicy1201;
import com.ic2port.fabric.v116.item.ChargeableItem1201;
import com.ic2port.fabric.v116.network.Ic2Packets1201;
import com.ic2port.fabric.v116.screen.LatheScreenHandler1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import com.ic2port.fabric.v116.util.Reg119;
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
public final class TurningTableBlockEntity1201 extends BlockEntity implements SidedInventory, NamedScreenHandlerFactory, Ic2Packets1201.MachineActionHandler, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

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

    public TurningTableBlockEntity1201() {
        super(ModBlocks1201.LATHE_ENTITY);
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
        String path = Reg119.ITEM.getId(stack.getItem()).getPath();
        return "turning_blank".equals(path) || "iron_turning_blank".equals(path);
    }

    public static boolean isLatheTool(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = Reg119.ITEM.getId(stack.getItem()).getPath();
        return "lathing_tool".equals(path) || "lathe_tool".equals(path)
                || "forge_hammer".equals(path) || "cutter".equals(path)
                || "electric_cutter".equals(path);
    }

    public boolean carveSegment(int segment) {
        if (segment < 0 || segment >= 5) return false;
        ItemStack blank = inventory[BLANK_SLOT];
        String blankPath = Reg119.ITEM.getId(blank.getItem()).getPath();
        if (targetRecipe == 1 && "iron_turning_blank".equals(blankPath)) {
            return false;
        }
        if (!isBlankItem(blank) || !isLatheTool(inventory[TOOL_SLOT])) {
            return false;
        }
        ItemStack tool = inventory[TOOL_SLOT];
        if ("electric_cutter".equals(Reg119.ITEM.getId(tool.getItem()).getPath())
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
        String blankPath = Reg119.ITEM.getId(inventory[BLANK_SLOT].getItem()).getPath();
        String outId = null;
        if (targetRecipe == 0 && Arrays.equals(profile, IRON_SHAFT_PATTERN)) {
            outId = "iron_shaft";
        } else if (targetRecipe == 1 && !"iron_turning_blank".equals(blankPath)
                && Arrays.equals(profile, BRONZE_SHAFT_PATTERN)) {
            outId = "bronze_shaft";
        }
        if (outId == null) return;
        String toolPath = Reg119.ITEM.getId(tool.getItem()).getPath();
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
            if (tool.getDamage() + 1 >= tool.getMaxDamage()) {
                inventory[TOOL_SLOT] = ItemStack.EMPTY;
            } else {
                tool.setDamage(tool.getDamage() + 1);
            }
        }
        Arrays.fill(profile, 5);
        markDirty();
    }

    private boolean canAcceptOutput(ItemStack stack) {
        ItemStack out = inventory[OUTPUT_SLOT];
        if (out.isEmpty()) return true;
        return com.ic2port.fabric.v116.util.Misc116.canCombine(out, stack) && out.getCount() < out.getMaxCount();
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("kinetic", kineticBuffer);
        nbt.putInt("target", targetRecipe);
        nbt.putIntArray("profile", profile);
        NbtList items = new NbtList();
        for (int i = 0; i < SIZE; i++) {
            NbtCompound entry = new NbtCompound();
            entry.putByte("Slot", (byte) i);
            if (!inventory[i].isEmpty()) inventory[i].writeNbt(entry);
            items.add(entry);
        }
        nbt.put("Items", items);
    

        return nbt;

    }

    @Override public void fromTag(net.minecraft.block.BlockState state, NbtCompound nbt) {
        super.fromTag(state, nbt);
        kineticBuffer = Math.max(0, Math.min(MAX_KINETIC, nbt.getInt("kinetic")));
        targetRecipe = Math.max(0, Math.min(1, nbt.getInt("target")));
        int[] saved = nbt.getIntArray("profile");
        for (int i = 0; i < 5; i++) {
            profile[i] = i < saved.length ? Math.max(1, Math.min(5, saved[i])) : 5;
        }
        Arrays.fill(inventory, ItemStack.EMPTY);
        NbtList items = nbt.getList("Items", 10);
        for (int i = 0; i < items.size(); i++) {
            NbtCompound entry = items.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < SIZE && entry.contains("id")) inventory[slot] = ItemStack.fromNbt(entry);
        }
    }

    @Override public Text getDisplayName() { return com.ic2port.fabric.v116.util.Text119.translatable("block.ic2port.lathe"); }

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
        if (slot == BLANK_SLOT && (stack.isEmpty() || !com.ic2port.fabric.v116.util.Misc116.isOf(inventory[BLANK_SLOT], stack.getItem()))) {
            Arrays.fill(profile, 5);
        }
        inventory[slot] = stack;
        if (!stack.isEmpty() && stack.getCount() > getMaxCountPerStack()) stack.setCount(getMaxCountPerStack());
        markDirty();
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && world.getBlockEntity(pos) == this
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
}
