package com.ic2port.fabric.v1201.item;

import com.ic2port.fabric.v1201.ModItems1201;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.FluidDrainable;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.Identifier;

/** Single-use/universal 1,000 mB cell that transfers fluids transactionally with tanks. */
public final class FluidCellItem1201 extends Item {
    private static final String FLUID_KEY = "fluidId";

    public FluidCellItem1201() { this(64); }

    public FluidCellItem1201(int maxCount) { super(new Item.Settings().maxCount(maxCount)); }

    public static Storage<FluidVariant> storageFor(ItemStack stack, ContainerItemContext context) {
        return new CellFluidStorage(stack, context);
    }

    private static final class CellFluidStorage implements SingleSlotStorage<FluidVariant> {
        private final ContainerItemContext context;

        CellFluidStorage(ItemStack initialStack, ContainerItemContext context) {
            this.context = context;
        }

        private ItemStack currentStack() {
            return context.getItemVariant().toStack();
        }

        @Override public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource == null || resource.isBlank() || maxAmount < FluidConstants.BUCKET || context.getAmount() < 1) {
                return 0;
            }
            if (!isFillableEmptyCell(currentStack())) return 0;
            ItemStack filled = filledCell(resource);
            if (filled.isEmpty()) return 0;
            if (context.getItemVariant().getItem() == ModItems1201.byId("universal_fluid_cell")) {
                filled = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
                setFluid(filled, resource);
            }
            return context.exchange(ItemVariant.of(filled), 1, transaction) == 1 ? FluidConstants.BUCKET : 0;
        }

        @Override public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            FluidVariant cur = getResource();
            if (cur.isBlank() || !cur.equals(resource) || maxAmount < FluidConstants.BUCKET || context.getAmount() < 1) {
                return 0;
            }
            Item empty = ModItems1201.byId("empty_cell");
            Item curItem = context.getItemVariant().getItem();
            ItemVariant next = (curItem == ModItems1201.byId("universal_fluid_cell") || empty == null)
                    ? ItemVariant.of(curItem)
                    : ItemVariant.of(empty);
            return context.exchange(next, 1, transaction) == 1 ? FluidConstants.BUCKET : 0;
        }

        @Override public boolean isResourceBlank() { return getResource().isBlank(); }
        @Override public FluidVariant getResource() { return fluid(currentStack()); }
        @Override public long getAmount() { return isResourceBlank() ? 0 : FluidConstants.BUCKET; }
        @Override public long getCapacity() { return FluidConstants.BUCKET; }
    }

    public static FluidVariant fluid(ItemStack stack) {
        if (stack.getNbt() == null || !stack.getNbt().contains(FLUID_KEY)) {
            String name = Registries.ITEM.getId(stack.getItem()).getPath();
            if (!name.endsWith("_cell") || name.equals("empty_cell") || name.equals("fluid_cell")
                    || name.equals("universal_fluid_cell")) return FluidVariant.blank();
            String fluid = name.substring(0, name.length() - 5);
            if (fluid.equals("water")) return FluidVariant.of(Fluids.WATER);
            if (fluid.equals("lava")) return FluidVariant.of(Fluids.LAVA);
            if (fluid.equals("cf")) fluid = "construction_foam";
            else if (fluid.equals("compressed_air")) fluid = "air";
            else if (fluid.equals("biofuel")) fluid = "biogas";
            var defaultId = new Identifier("ic2port", fluid);
            return Registries.FLUID.containsId(defaultId) ? FluidVariant.of(Registries.FLUID.get(defaultId)) : FluidVariant.blank();
        }
        Identifier id = Identifier.tryParse(
                stack.getNbt().getString(FLUID_KEY));
        if (id == null || !Registries.FLUID.containsId(id)) return FluidVariant.blank();
        return FluidVariant.of(Registries.FLUID.get(id));
    }

    public static void setFluid(ItemStack stack, FluidVariant variant) {
        if (variant.isBlank()) {
            // Explicitly empty overrides a named filled cell's initial contents.
            stack.getOrCreateNbt().putString(FLUID_KEY, "");
            return;
        }
        NbtCompound nbt = stack.getOrCreateNbt();
        nbt.putString(FLUID_KEY, Registries.FLUID.getId(variant.getFluid()).toString());
    }

    public static void clearFluid(ItemStack stack) {
        if (stack.isEmpty()) return;
        Item univ = ModItems1201.byId("universal_fluid_cell");
        Item generic = ModItems1201.byId("fluid_cell");
        if (stack.isOf(univ) || stack.isOf(generic)) {
            stack.removeSubNbt(FLUID_KEY);
            if (stack.getNbt() != null && stack.getNbt().isEmpty()) {
                stack.setNbt(null);
            }
        } else {
            setFluid(stack, FluidVariant.blank());
        }
    }

    private static void drainSourceBlock(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof FluidDrainable drainable
                && !(state.getBlock() instanceof FluidBlock)) {
            drainable.tryDrainFluid(world, pos, state);
        } else {
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }
    }

    public static ItemStack filledCell(FluidVariant variant) {
        if (variant == null || variant.isBlank()) return ItemStack.EMPTY;
        String path = Registries.FLUID.getId(variant.getFluid()).getPath();
        Item specific = ModItems1201.byId(path + "_cell");
        if (specific != null) {
            return new ItemStack(specific);
        }
        Item universal = ModItems1201.byId("universal_fluid_cell");
        if (universal == null) universal = ModItems1201.byId("fluid_cell");
        if (universal == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(universal);
        setFluid(stack, variant);
        return stack;
    }

    @Override public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        FluidVariant variant = fluid(stack);
        if (!variant.isBlank()) {
            Text fluidName = variant.getFluid().getDefaultState().getBlockState().getBlock().getName();
            tooltip.add(Text.translatable("tooltip.ic2port.fluid_cell_mb", fluidName));
        }
    }

    private static boolean isFuelJetpackTarget(ItemStack stack, Item jetpackItem) {
        if (stack.isEmpty()) return false;
        boolean matches = stack.isOf(jetpackItem)
                || (ElectricArmorItem1201.isJetpackAttached(stack)
                && !ElectricArmorItem1201.isAttachedElectricJetpack(stack));
        return matches && ElectricArmorItem1201.getFuel(stack) < 30_000;
    }

    private static ItemStack resolveFuelJetpackTarget(PlayerEntity user, Hand hand) {
        Item jetpackItem = ModItems1201.byId("jetpack");
        if (jetpackItem == null) return ItemStack.EMPTY;
        ItemStack chest = user.getEquippedStack(EquipmentSlot.CHEST);
        if (isFuelJetpackTarget(chest, jetpackItem)) return chest;
        ItemStack other = user.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
        if (isFuelJetpackTarget(other, jetpackItem)) return other;
        return ItemStack.EMPTY;
    }

    public static boolean isFillableEmptyCell(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof FluidCellItem1201)) return false;
        String path = Registries.ITEM.getId(stack.getItem()).getPath();
        return ("empty_cell".equals(path) || "fluid_cell".equals(path) || "universal_fluid_cell".equals(path))
                && fluid(stack).isBlank();
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        FluidVariant cellFluid = fluid(stack);
        if (user.isSneaking() && !cellFluid.isBlank()
                && "ic2port:biogas".equals(Registries.FLUID.getId(cellFluid.getFluid()).toString())) {
            ItemStack jetpackTarget = resolveFuelJetpackTarget(user, hand);
            if (!jetpackTarget.isEmpty()) {
                if (!world.isClient) {
                    ElectricArmorItem1201.addFuel(jetpackTarget, 1000);
                    if (!playerIsCreative(user)) {
                        if (stack.isOf(ModItems1201.byId("universal_fluid_cell"))) {
                            if (stack.getCount() == 1) clearFluid(stack);
                            else {
                                stack.decrement(1);
                                ItemStack empty = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
                                user.getInventory().offerOrDrop(empty);
                            }
                        } else {
                            stack.decrement(1);
                            Item emptyCell = ModItems1201.byId("empty_cell");
                            if (emptyCell != null) user.getInventory().offerOrDrop(new ItemStack(emptyCell));
                        }
                    }
                }
                return TypedActionResult.success(stack, world.isClient);
            }
        }
        if (!isFillableEmptyCell(stack)) return TypedActionResult.pass(stack);
        BlockHitResult hit = raycast(world, user, RaycastContext.FluidHandling.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return TypedActionResult.pass(stack);
        BlockPos pos = hit.getBlockPos();
        if (!user.canModifyBlocks() || !world.canPlayerModifyAt(user, pos)) return TypedActionResult.fail(stack);
        var fluidState = world.getFluidState(pos);
        if (!fluidState.isStill() || fluidState.isEmpty()) return TypedActionResult.pass(stack);
        if (!world.isClient) {
            FluidVariant picked = FluidVariant.of(fluidState.getFluid());
            if (!playerIsCreative(user)) drainSourceBlock(world, pos);
            if (stack.getCount() == 1 && !stack.isOf(ModItems1201.byId("empty_cell"))) {
                if (stack.isOf(ModItems1201.byId("universal_fluid_cell")) || stack.isOf(ModItems1201.byId("fluid_cell"))) {
                    setFluid(stack, picked);
                } else {
                    user.setStackInHand(hand, filledCell(picked));
                }
            } else {
                boolean keepUniv = stack.isOf(ModItems1201.byId("universal_fluid_cell"));
                ItemStack filled;
                if (keepUniv) {
                    filled = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
                    setFluid(filled, picked);
                } else {
                    filled = filledCell(picked);
                }
                if (!playerIsCreative(user)) stack.decrement(1);
                user.getInventory().offerOrDrop(filled);
            }
            world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 0.7f, 1.0f);
            user.getItemCooldownManager().set(this, 4);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        PlayerEntity player = context.getPlayer();
        ItemStack stack = context.getStack();
        Hand hand = context.getHand();
        FluidVariant heldFluid = fluid(stack);
        if (player != null && player.isSneaking() && !heldFluid.isBlank()
                && "ic2port:biogas".equals(Registries.FLUID.getId(heldFluid.getFluid()).toString())
                && !resolveFuelJetpackTarget(player, hand).isEmpty()) {
            TypedActionResult<ItemStack> refuelRes = use(world, player, hand);
            if (refuelRes.getResult().isAccepted()) return refuelRes.getResult();
        }
        boolean fillable = isFillableEmptyCell(stack);
        if (world.isClient) {
            if (FluidStorage.SIDED.find(world, pos, context.getSide()) != null) {
                return (!heldFluid.isBlank() || fillable) ? ActionResult.SUCCESS : ActionResult.PASS;
            }
            if (fillable && world.getFluidState(pos).isStill() && !world.getFluidState(pos).isEmpty()) return ActionResult.SUCCESS;
            return heldFluid.isBlank() ? ActionResult.PASS : ActionResult.SUCCESS;
        }
        if (player != null && !world.canPlayerModifyAt(player, pos)) return ActionResult.FAIL;

        Storage<FluidVariant> storage = FluidStorage.SIDED.find(world, pos, context.getSide());
        if (storage != null) {
            if (!heldFluid.isBlank() || fillable) {
                boolean wasEmpty = heldFluid.isBlank();
                if (transfer(stack, storage, player, hand)) {
                    world.playSound(null, pos,
                            wasEmpty ? SoundEvents.ITEM_BUCKET_FILL : SoundEvents.ITEM_BUCKET_EMPTY,
                            SoundCategory.BLOCKS, 0.6f, 1.0f);
                    if (player != null) player.getItemCooldownManager().set(this, 4);
                    return ActionResult.CONSUME;
                }
                return ActionResult.PASS;
            }
            return ActionResult.PASS;
        }

        BlockState state = world.getBlockState(pos);
        if (fillable && state.getFluidState().isStill() && !state.getFluidState().isEmpty()
                && (player == null || player.canModifyBlocks())) {
            FluidVariant picked = FluidVariant.of(state.getFluidState().getFluid());
            if (!playerIsCreative(player)) drainSourceBlock(world, pos);
            if (stack.getCount() == 1 && !stack.isOf(ModItems1201.byId("empty_cell"))) {
                if (stack.isOf(ModItems1201.byId("universal_fluid_cell")) || stack.isOf(ModItems1201.byId("fluid_cell"))) {
                    setFluid(stack, picked);
                } else if (player != null) {
                    player.setStackInHand(hand, filledCell(picked));
                }
            } else if (player != null) {
                boolean keepUniv = stack.isOf(ModItems1201.byId("universal_fluid_cell"));
                ItemStack filled;
                if (keepUniv) {
                    filled = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
                    setFluid(filled, picked);
                } else {
                    filled = filledCell(picked);
                }
                if (!playerIsCreative(player)) stack.decrement(1);
                player.getInventory().offerOrDrop(filled);
            }
            world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 0.7f, 1.0f);
            return ActionResult.CONSUME;
        }

        BlockPos placePos = state.isReplaceable() ? pos : pos.offset(context.getSide());
        if (!heldFluid.isBlank() && world.getBlockState(placePos).isReplaceable()
                && (player == null || (player.canModifyBlocks() && world.canPlayerModifyAt(player, placePos)))) {
            String fPath = Registries.FLUID.getId(heldFluid.getFluid()).getPath();
            if ("air".equals(fPath) || "steam".equals(fPath) || "superheated_steam".equals(fPath)
                    || "biogas".equals(fPath) || "hydrogen".equals(fPath)
                    || "oxygen".equals(fPath) || "methane".equals(fPath) || "weed_ex".equals(fPath)) {
                return ActionResult.PASS;
            }
            if (heldFluid.isOf(Fluids.WATER) && world.getDimension().ultrawarm()) {
                world.playSound(null, placePos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.5f, 1.5f);
                emptyOneCell(stack, player, hand);
                return ActionResult.CONSUME;
            }
            BlockState fluidBlock = heldFluid.getFluid().getDefaultState().getBlockState();
            if (!fluidBlock.isAir()) {
                world.setBlockState(placePos, fluidBlock);
                world.playSound(null, placePos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.7f, 1.0f);
                emptyOneCell(stack, player, hand);
                return ActionResult.CONSUME;
            }
        }
        return ActionResult.PASS;
    }

    private boolean transfer(ItemStack stack, Storage<FluidVariant> storage, PlayerEntity player, Hand hand) {
        FluidVariant current = fluid(stack);
        try (Transaction transaction = Transaction.openOuter()) {
            if (current.isBlank()) {
                if (!isFillableEmptyCell(stack)) return false;
                for (StorageView<FluidVariant> view : storage) {
                    if (view.isResourceBlank()) continue;
                    FluidVariant candidate = view.getResource();
                    if (storage.extract(candidate, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET) {
                        transaction.commit();
                        if (stack.getCount() == 1 && stack.isOf(ModItems1201.byId("universal_fluid_cell"))) {
                            setFluid(stack, candidate);
                        } else if (player != null) {
                            boolean keepUniv = stack.isOf(ModItems1201.byId("universal_fluid_cell"));
                            ItemStack filled;
                            if (keepUniv) {
                                filled = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
                                setFluid(filled, candidate);
                            } else {
                                filled = filledCell(candidate);
                            }
                            if (!playerIsCreative(player)) stack.decrement(1);
                            player.getInventory().offerOrDrop(filled);
                        }
                        return true;
                    }
                }
            } else if (storage.insert(current, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET) {
                transaction.commit();
                emptyOneCell(stack, player, hand);
                return true;
            }
        }
        return false;
    }

    private static void emptyOneCell(ItemStack stack, PlayerEntity player, Hand hand) {
        if (playerIsCreative(player)) return;
        Item empty = ModItems1201.byId("empty_cell");
        boolean isUniversal = stack.isOf(ModItems1201.byId("universal_fluid_cell"));
        if (stack.getCount() == 1) {
            if (isUniversal || empty == null) {
                clearFluid(stack);
            } else if (player != null) {
                player.setStackInHand(hand, new ItemStack(empty));
            }
            return;
        }
        if (isUniversal) {
            ItemStack emptied = stack.copyWithCount(1);
            clearFluid(emptied);
            stack.decrement(1);
            if (player != null) player.getInventory().offerOrDrop(emptied);
            return;
        }
        stack.decrement(1);
        if (player != null && empty != null) {
            player.getInventory().offerOrDrop(new ItemStack(empty));
        }
    }

    private static boolean playerIsCreative(PlayerEntity player) {
        return player != null && player.getAbilities().creativeMode;
    }
}
