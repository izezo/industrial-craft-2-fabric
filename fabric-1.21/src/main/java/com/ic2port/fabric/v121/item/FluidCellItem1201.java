package com.ic2port.fabric.v121.item;

import com.ic2port.fabric.v121.ModItems1201;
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
import net.minecraft.item.Item.TooltipContext;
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
    private static final String AMOUNT_KEY = "fluidMb";
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;

    public FluidCellItem1201() { this(64); }

    public FluidCellItem1201(int maxCount) { super(new Item.Settings().maxCount(maxCount)); }

    public FluidCellItem1201(int maxCount, Item.Settings settings) { super(settings.maxCount(maxCount)); }

    public static boolean isUniversalCell(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.isOf(ModItems1201.byId("universal_fluid_cell"))
                || stack.isOf(ModItems1201.byId("fluid_cell"));
    }

    public static int amountMb(ItemStack stack) {
        if (stack == null || stack.isEmpty() || fluid(stack).isBlank()) return 0;
        NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
        if (nbt != null && nbt.contains(AMOUNT_KEY)) {
            return Math.max(1, Math.min(1000, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, AMOUNT_KEY)));
        }
        return 1000;
    }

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
            if (resource == null || resource.isBlank() || context.getAmount() < 1) {
                return 0;
            }
            ItemStack cur = currentStack();
            if (isUniversalCell(cur)) {
                FluidVariant curFluid = fluid(cur);
                int curMb = amountMb(cur);
                if (!curFluid.isBlank() && !curFluid.equals(resource)) return 0;
                int roomMb = 1000 - curMb;
                long addMb = Math.min(roomMb, maxAmount / DROPLETS_PER_MB);
                if (addMb <= 0) return 0;
                ItemStack filled = cur.copyWithCount(1);
                setFluid(filled, resource, curMb + (int) addMb);
                return context.exchange(ItemVariant.of(filled), 1, transaction) == 1
                        ? addMb * DROPLETS_PER_MB : 0;
            }
            if (maxAmount < FluidConstants.BUCKET || !isFillableEmptyCell(cur)) {
                return 0;
            }
            ItemStack filled = filledCell(resource);
            if (filled.isEmpty()) return 0;
            return context.exchange(ItemVariant.of(filled), 1, transaction) == 1 ? FluidConstants.BUCKET : 0;
        }

        @Override public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            FluidVariant cur = getResource();
            if (cur.isBlank() || !cur.equals(resource) || context.getAmount() < 1) {
                return 0;
            }
            ItemStack curStack = currentStack();
            if (isUniversalCell(curStack)) {
                int curMb = amountMb(curStack);
                long takeMb = Math.min(curMb, maxAmount / DROPLETS_PER_MB);
                if (takeMb <= 0) return 0;
                ItemStack nextStack = curStack.copyWithCount(1);
                setFluid(nextStack, cur, curMb - (int) takeMb);
                return context.exchange(ItemVariant.of(nextStack), 1, transaction) == 1
                        ? takeMb * DROPLETS_PER_MB : 0;
            }
            if (maxAmount < FluidConstants.BUCKET) {
                return 0;
            }
            Item empty = ModItems1201.byId("empty_cell");
            Item curItem = context.getItemVariant().getItem();
            ItemVariant next = empty == null ? ItemVariant.of(curItem) : ItemVariant.of(empty);
            return context.exchange(next, 1, transaction) == 1 ? FluidConstants.BUCKET : 0;
        }

        @Override public boolean isResourceBlank() { return getResource().isBlank(); }
        @Override public FluidVariant getResource() { return fluid(currentStack()); }
        @Override public long getAmount() { return isResourceBlank() ? 0 : amountMb(currentStack()) * DROPLETS_PER_MB; }
        @Override public long getCapacity() { return FluidConstants.BUCKET; }
    }

    public static FluidVariant fluid(ItemStack stack) {
        if (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains(FLUID_KEY)) {
            String name = Registries.ITEM.getId(stack.getItem()).getPath();
            if (!name.endsWith("_cell") || name.equals("empty_cell") || name.equals("fluid_cell")
                    || name.equals("universal_fluid_cell")) return FluidVariant.blank();
            String fluid = name.substring(0, name.length() - 5);
            if (fluid.equals("water")) return FluidVariant.of(Fluids.WATER);
            if (fluid.equals("lava")) return FluidVariant.of(Fluids.LAVA);
            if (fluid.equals("cf")) fluid = "construction_foam";
            else if (fluid.equals("compressed_air")) fluid = "air";
            else if (fluid.equals("biofuel")) fluid = "biogas";
            var defaultId = Identifier.of("ic2port", fluid);
            return Registries.FLUID.containsId(defaultId) ? FluidVariant.of(Registries.FLUID.get(defaultId)) : FluidVariant.blank();
        }
        Identifier id = Identifier.tryParse(
                com.ic2port.fabric.v121.util.Nbt121.getString(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), FLUID_KEY));
        if (id == null || !Registries.FLUID.containsId(id)) return FluidVariant.blank();
        return FluidVariant.of(Registries.FLUID.get(id));
    }

    public static void setFluid(ItemStack stack, FluidVariant variant) {
        if (variant.isBlank()) {
            // Explicitly empty overrides a named filled cell's initial contents.
            com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, nbt -> {
                nbt.putString(FLUID_KEY, "");
                nbt.remove(AMOUNT_KEY);
            });
            return;
        }
        com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, nbt -> {
            nbt.putString(FLUID_KEY, Registries.FLUID.getId(variant.getFluid()).toString());
            nbt.remove(AMOUNT_KEY);
        });
    }

    public static void setFluid(ItemStack stack, FluidVariant variant, int mb) {
        if (variant == null || variant.isBlank() || mb <= 0) {
            clearFluid(stack);
            return;
        }
        int clamped = Math.max(1, Math.min(1000, mb));
        com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, nbt -> {
            nbt.putString(FLUID_KEY, Registries.FLUID.getId(variant.getFluid()).toString());
            if (clamped < 1000) {
                nbt.putInt(AMOUNT_KEY, clamped);
            } else {
                nbt.remove(AMOUNT_KEY);
            }
        });
    }

    public static void clearFluid(ItemStack stack) {
        if (stack.isEmpty()) return;
        if (isUniversalCell(stack)) {
            com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, nbt -> {
                nbt.remove(FLUID_KEY);
                nbt.remove(AMOUNT_KEY);
            });
        } else {
            setFluid(stack, FluidVariant.blank());
        }
    }

    private static boolean canModifyBlockEvent(World world, PlayerEntity player, BlockPos pos) {
        return player == null || com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos);
    }

    private static boolean drainSourceBlock(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof FluidDrainable drainable
                && !(state.getBlock() instanceof FluidBlock)) {
            return !drainable.tryDrainFluid(null, world, pos, state).isEmpty();
        }
        return world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
    }

    public static ItemStack filledCell(FluidVariant variant) {
        if (variant == null || variant.isBlank()) return ItemStack.EMPTY;
        String path = Registries.FLUID.getId(variant.getFluid()).getPath();
        Item specific = ModItems1201.byId(path + "_cell");
        if (specific != null) {
            return new ItemStack(specific);
        }
        Item empty = ModItems1201.byId("empty_cell");
        if (empty == null) empty = ModItems1201.byId("universal_fluid_cell");
        if (empty == null) empty = ModItems1201.byId("fluid_cell");
        if (empty == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(empty);
        setFluid(stack, variant);
        return stack;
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
        FluidVariant variant = fluid(stack);
        if (!variant.isBlank()) {
            Text fluidName = variant.getFluid().getDefaultState().getBlockState().getBlock().getName();
            int mb = amountMb(stack);
            if (mb < 1000) {
                tooltip.add(Text.translatable("tooltip.ic2port.fluid_cell_amount", fluidName, mb));
            } else {
                tooltip.add(Text.translatable("tooltip.ic2port.fluid_cell_mb", fluidName));
            }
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
                int mb = amountMb(stack);
                if (mb <= 0) return TypedActionResult.pass(stack);
                int curFuel = ElectricArmorItem1201.getFuel(jetpackTarget);
                int room = 30_000 - curFuel;
                if (room <= 0) return TypedActionResult.pass(stack);
                boolean uni = isUniversalCell(stack);
                if (!uni && curFuel > 30_000 - (mb / 2)) return TypedActionResult.pass(stack);
                int used = uni ? Math.min(mb, room) : mb;
                if (!world.isClient) {
                    ElectricArmorItem1201.addFuel(jetpackTarget, used);
                    if (!playerIsCreative(user)) {
                        if (uni) {
                            int left = mb - used;
                            if (stack.getCount() == 1) {
                                if (left > 0) setFluid(stack, cellFluid, left);
                                else clearFluid(stack);
                            } else {
                                stack.decrement(1);
                                ItemStack rem = new ItemStack(stack.getItem());
                                if (left > 0) setFluid(rem, cellFluid, left);
                                user.getInventory().offerOrDrop(rem);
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
        if (!fluidState.isStill() || fluidState.isEmpty()
                || !(world.getBlockState(pos).getBlock() instanceof FluidDrainable)) return TypedActionResult.pass(stack);
        if (!world.isClient) {
            if (!canModifyBlockEvent(world, user, pos)) {
                return TypedActionResult.fail(stack);
            }
            FluidVariant picked = FluidVariant.of(fluidState.getFluid());
            if (!playerIsCreative(user) && !drainSourceBlock(world, pos)) {
                return TypedActionResult.fail(stack);
            }
            if (!playerIsCreative(user) && stack.getCount() == 1 && !stack.isOf(ModItems1201.byId("empty_cell"))) {
                if (stack.isOf(ModItems1201.byId("universal_fluid_cell")) || stack.isOf(ModItems1201.byId("fluid_cell"))) {
                    setFluid(stack, picked);
                } else {
                    user.setStackInHand(hand, filledCell(picked));
                }
            } else {
                boolean keepUniv = isUniversalCell(stack);
                ItemStack filled;
                if (keepUniv) {
                    filled = new ItemStack(stack.getItem());
                    setFluid(filled, picked);
                } else {
                    filled = filledCell(picked);
                }
                if (!playerIsCreative(user)) stack.decrement(1);
                user.getInventory().offerOrDrop(filled);
            }
            world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 0.7f, 1.0f);
            //? if <1.21.2 {
            user.getItemCooldownManager().set(this, 4);
            //? } else {
            /*user.getItemCooldownManager().set(user.getStackInHand(hand), 4);*/
            //? }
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
            //? if <1.21.2 {
            var refuelRes = use(world, player, hand);
            if (refuelRes.getResult().isAccepted()) return refuelRes.getResult();
            //? } else {
            /*net.minecraft.util.ActionResult refuelRes = use(world, player, hand);
            if (refuelRes.isAccepted()) return refuelRes;*/
            //? }
        }
        boolean fillable = isFillableEmptyCell(stack);
        if (world.isClient) {
            if (FluidStorage.SIDED.find(world, pos, context.getSide()) != null) {
                return (!heldFluid.isBlank() || fillable) ? ActionResult.SUCCESS : ActionResult.PASS;
            }
            if (fillable && world.getFluidState(pos).isStill() && !world.getFluidState(pos).isEmpty()) return ActionResult.SUCCESS;
            return heldFluid.isBlank() ? ActionResult.PASS : ActionResult.SUCCESS;
        }
        if (player != null && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, world.getBlockState(pos), world.getBlockEntity(pos))) return ActionResult.FAIL;

        Storage<FluidVariant> storage = FluidStorage.SIDED.find(world, pos, context.getSide());
        if (storage != null) {
            if (!heldFluid.isBlank() || fillable) {
                boolean wasEmpty = heldFluid.isBlank();
                if (transfer(stack, storage, player, hand)) {
                    world.playSound(null, pos,
                            wasEmpty ? SoundEvents.ITEM_BUCKET_FILL : SoundEvents.ITEM_BUCKET_EMPTY,
                            SoundCategory.BLOCKS, 0.6f, 1.0f);
                    //? if <1.21.2 {
                    if (player != null) player.getItemCooldownManager().set(this, 4);
                    //? } else {
                    /*if (player != null) player.getItemCooldownManager().set(stack, 4);*/
                    //? }
                    return ActionResult.CONSUME;
                }
                return ActionResult.PASS;
            }
            return ActionResult.PASS;
        }

        BlockState state = world.getBlockState(pos);
        if (fillable && state.getFluidState().isStill() && !state.getFluidState().isEmpty()
                && state.getBlock() instanceof FluidDrainable
                && (player == null || player.canModifyBlocks())) {
            if (!canModifyBlockEvent(world, player, pos)) {
                return ActionResult.FAIL;
            }
            FluidVariant picked = FluidVariant.of(state.getFluidState().getFluid());
            if (!playerIsCreative(player) && !drainSourceBlock(world, pos)) {
                return ActionResult.FAIL;
            }
            if (!playerIsCreative(player) && stack.getCount() == 1 && !stack.isOf(ModItems1201.byId("empty_cell"))) {
                if (stack.isOf(ModItems1201.byId("universal_fluid_cell")) || stack.isOf(ModItems1201.byId("fluid_cell"))) {
                    setFluid(stack, picked);
                } else if (player != null) {
                    player.setStackInHand(hand, filledCell(picked));
                }
            } else if (player != null) {
                boolean keepUniv = isUniversalCell(stack);
                ItemStack filled;
                if (keepUniv) {
                    filled = new ItemStack(stack.getItem());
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
        var existingFluid = world.getFluidState(placePos);
        boolean sameStillSource = existingFluid.isStill() && existingFluid.getFluid() == heldFluid.getFluid();
        if (!heldFluid.isBlank() && amountMb(stack) >= 1000 && world.getBlockState(placePos).isReplaceable()
                && !sameStillSource
                && (player == null || (player.canModifyBlocks() && world.canPlayerModifyAt(player, placePos)))) {
            String fPath = Registries.FLUID.getId(heldFluid.getFluid()).getPath();
            if ("air".equals(fPath) || "steam".equals(fPath) || "superheated_steam".equals(fPath)
                    || "biogas".equals(fPath) || "hydrogen".equals(fPath)
                    || "oxygen".equals(fPath) || "methane".equals(fPath) || "weed_ex".equals(fPath)) {
                return ActionResult.PASS;
            }
            if (!canModifyBlockEvent(world, player, placePos)) {
                return ActionResult.FAIL;
            }
            if (heldFluid.isOf(Fluids.WATER) && com.ic2port.fabric.v121.util.World121.isUltrawarm(world)) {
                world.playSound(null, placePos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.5f, 1.5f);
                emptyOneCell(stack, player, hand);
                return ActionResult.CONSUME;
            }
            BlockState fluidBlock = heldFluid.getFluid().getDefaultState().getBlockState();
            if (!fluidBlock.isAir()) {
                if (!world.setBlockState(placePos, fluidBlock)) return ActionResult.FAIL;
                world.playSound(null, placePos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.7f, 1.0f);
                emptyOneCell(stack, player, hand);
                return ActionResult.CONSUME;
            }
        }
        return ActionResult.PASS;
    }

    private boolean transfer(ItemStack stack, Storage<FluidVariant> storage, PlayerEntity player, Hand hand) {
        FluidVariant current = fluid(stack);
        boolean universal = isUniversalCell(stack);
        try (Transaction transaction = Transaction.openOuter()) {
            if (current.isBlank()) {
                if (!isFillableEmptyCell(stack)) return false;
                for (StorageView<FluidVariant> view : storage) {
                    if (view.isResourceBlank()) continue;
                    FluidVariant candidate = view.getResource();
                    if (universal) {
                        if (player == null && stack.getCount() != 1) continue; /* BUG-53-CELL */
                        long availMb = Math.min(1000L, view.getAmount() / DROPLETS_PER_MB);
                        if (availMb <= 0) continue;
                        long extracted = storage.extract(candidate, availMb * DROPLETS_PER_MB, transaction);
                        int extractedMb = (int) (extracted / DROPLETS_PER_MB);
                        if (extractedMb > 0 && extracted == extractedMb * DROPLETS_PER_MB) {
                            transaction.commit();
                            if (stack.getCount() == 1 && !playerIsCreative(player)) {
                                setFluid(stack, candidate, extractedMb);
                            } else if (player != null) {
                                ItemStack filled = new ItemStack(stack.getItem());
                                setFluid(filled, candidate, extractedMb);
                                if (!playerIsCreative(player)) stack.decrement(1);
                                player.getInventory().offerOrDrop(filled);
                            }
                            return true;
                        }
                    } else if (player != null && storage.extract(candidate, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET) {
                        transaction.commit();
                        if (player != null) {
                            ItemStack filled = filledCell(candidate);
                            if (!playerIsCreative(player)) stack.decrement(1);
                            player.getInventory().offerOrDrop(filled);
                        }
                        return true;
                    }
                }
            } else if (universal && (player != null || stack.getCount() == 1)) {
                int curMb = amountMb(stack);
                long inserted = storage.insert(current, curMb * DROPLETS_PER_MB, transaction);
                int insertedMb = (int) (inserted / DROPLETS_PER_MB);
                if (insertedMb > 0 && inserted == insertedMb * DROPLETS_PER_MB) {
                    transaction.commit();
                    if (!playerIsCreative(player)) {
                        int remaining = curMb - insertedMb;
                        if (stack.getCount() == 1) {
                            setFluid(stack, current, remaining);
                        } else if (player != null) {
                            ItemStack updated = new ItemStack(stack.getItem());
                            setFluid(updated, current, remaining);
                            stack.decrement(1);
                            player.getInventory().offerOrDrop(updated);
                        }
                    }
                    return true;
                }
            } else if (player != null && storage.insert(current, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET) {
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
        boolean isUniversal = isUniversalCell(stack);
        if (stack.getCount() == 1) {
            if (isUniversal || empty == null || player == null) {
                clearFluid(stack);
            } else {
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
