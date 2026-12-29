package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.fluid.compat.ContainerItemContext;
import com.ic2port.fabric.v114.fluid.compat.ItemVariant;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidStorage;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.Storage;
import com.ic2port.fabric.v114.fluid.compat.StorageView;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import com.ic2port.fabric.v114.fluid.compat.TransactionContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.nbt.CompoundTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.RayTraceContext;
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

    public static boolean isUniversalCell(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("universal_fluid_cell"))
                || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("fluid_cell"));
    }

    public static int amountMb(ItemStack stack) {
        if (stack == null || stack.isEmpty() || fluid(stack).isBlank()) return 0;
        CompoundTag nbt = stack.getTag();
        if (nbt != null && nbt.contains(AMOUNT_KEY)) {
            return Math.max(1, Math.min(1000, nbt.getInt(AMOUNT_KEY)));
        }
        return 1000;
    }

    public static Storage<FluidVariant> storageFor(ItemStack stack, ContainerItemContext context) {
        return new CellFluidStorage(stack, context);
    }

    private static final class CellFluidStorage implements com.ic2port.fabric.v114.fluid.compat.Storage<FluidVariant>, com.ic2port.fabric.v114.fluid.compat.StorageView<FluidVariant> {
        private final ContainerItemContext context;

        CellFluidStorage(ItemStack initialStack, ContainerItemContext context) {
            this.context = context;
        }

        @Override public java.util.Iterator<com.ic2port.fabric.v114.fluid.compat.StorageView<FluidVariant>> iterator() {
            return java.util.Collections.<com.ic2port.fabric.v114.fluid.compat.StorageView<FluidVariant>>singletonList(this).iterator();
        }

        private ItemStack currentStack() {
            return context.getItemVariant().toStack();
        }

        @Override public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource == null || resource.isBlank() || context.getAmount() != 1) {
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
                ItemStack filled = com.ic2port.fabric.v114.util.Misc119.copyWithCount(cur, 1);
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
            if (cur.isBlank() || !cur.equals(resource) || context.getAmount() != 1) {
                return 0;
            }
            ItemStack curStack = currentStack();
            if (isUniversalCell(curStack)) {
                int curMb = amountMb(curStack);
                long takeMb = Math.min(curMb, maxAmount / DROPLETS_PER_MB);
                if (takeMb <= 0) return 0;
                ItemStack nextStack = com.ic2port.fabric.v114.util.Misc119.copyWithCount(curStack, 1);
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
        if (stack.getTag() == null || !stack.getTag().contains(FLUID_KEY)) {
            String name = Reg119.ITEM.getId(stack.getItem()).getPath();
            if (!name.endsWith("_cell") || name.equals("empty_cell") || name.equals("fluid_cell")
                    || name.equals("universal_fluid_cell")) return FluidVariant.blank();
            String fluid = name.substring(0, name.length() - 5);
            if (fluid.equals("water")) return FluidVariant.of(Fluids.WATER);
            if (fluid.equals("lava")) return FluidVariant.of(Fluids.LAVA);
            if (fluid.equals("cf")) fluid = "construction_foam";
            else if (fluid.equals("compressed_air")) fluid = "air";
            else if (fluid.equals("biofuel")) fluid = "biogas";
            net.minecraft.util.Identifier defaultId = new Identifier("ic2port", fluid);
            return com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.FLUID, defaultId) ? FluidVariant.of(Reg119.FLUID.get(defaultId)) : FluidVariant.blank();
        }
        Identifier id = Identifier.tryParse(
                stack.getTag().getString(FLUID_KEY));
        if (id == null || !com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.FLUID, id)) return FluidVariant.blank();
        return FluidVariant.of(Reg119.FLUID.get(id));
    }

    public static void setFluid(ItemStack stack, FluidVariant variant) {
        if (variant.isBlank()) {
            // Explicitly empty overrides a named filled cell's initial contents.
            CompoundTag nbt = stack.getOrCreateTag();
            nbt.putString(FLUID_KEY, "");
            nbt.remove(AMOUNT_KEY);
            return;
        }
        CompoundTag nbt = stack.getOrCreateTag();
        nbt.putString(FLUID_KEY, Reg119.FLUID.getId(variant.getFluid()).toString());
        nbt.remove(AMOUNT_KEY);
    }

    public static void setFluid(ItemStack stack, FluidVariant variant, int mb) {
        if (variant == null || variant.isBlank() || mb <= 0) {
            clearFluid(stack);
            return;
        }
        int clamped = Math.max(1, Math.min(1000, mb));
        CompoundTag nbt = stack.getOrCreateTag();
        nbt.putString(FLUID_KEY, Reg119.FLUID.getId(variant.getFluid()).toString());
        if (clamped < 1000) {
            nbt.putInt(AMOUNT_KEY, clamped);
        } else {
            nbt.remove(AMOUNT_KEY);
        }
    }

    public static void clearFluid(ItemStack stack) {
        if (stack.isEmpty()) return;
        if (isUniversalCell(stack)) {
            stack.removeSubTag(FLUID_KEY);
            stack.removeSubTag(AMOUNT_KEY);
            if (stack.getTag() != null && stack.getTag().isEmpty()) {
                stack.setTag(null);
            }
        } else {
            setFluid(stack, FluidVariant.blank());
        }
    }

    private static boolean canModifyBlockEvent(World world, PlayerEntity player, BlockPos pos) {
        return player == null || com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos);
    }

    private static boolean drainSourceBlock(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof FluidDrainable
                && !(state.getBlock() instanceof FluidBlock)) { FluidDrainable drainable = (FluidDrainable) (state.getBlock()); 
            return drainable.tryDrainFluid(world, pos, state) != Fluids.EMPTY;
        }
        return world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
    }

    public static ItemStack filledCell(FluidVariant variant) {
        if (variant == null || variant.isBlank()) return ItemStack.EMPTY;
        String path = Reg119.FLUID.getId(variant.getFluid()).getPath();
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

    @Override public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        FluidVariant variant = fluid(stack);
        if (!variant.isBlank()) {
            Text fluidName = com.ic2port.fabric.v114.util.Misc116.nameOf(variant.getFluid().getDefaultState().getBlockState().getBlock());
            int mb = amountMb(stack);
            if (mb < 1000) {
                tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.fluid_cell_amount", fluidName, mb));
            } else {
                tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.fluid_cell_mb", fluidName));
            }
        }
    }

    private static boolean isFuelJetpackTarget(ItemStack stack, Item jetpackItem) {
        if (stack.isEmpty()) return false;
        boolean matches = com.ic2port.fabric.v114.util.Misc116.isOf(stack, jetpackItem)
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
        String path = Reg119.ITEM.getId(stack.getItem()).getPath();
        return ("empty_cell".equals(path) || "fluid_cell".equals(path) || "universal_fluid_cell".equals(path))
                && fluid(stack).isBlank();
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        FluidVariant cellFluid = fluid(stack);
        if (user.isSneaking() && !cellFluid.isBlank()
                && "ic2port:biogas".equals(Reg119.FLUID.getId(cellFluid.getFluid()).toString())) {
            ItemStack jetpackTarget = resolveFuelJetpackTarget(user, hand);
            if (!jetpackTarget.isEmpty()) {
                int mb = amountMb(stack);
                if (mb <= 0) return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
                int curFuel = ElectricArmorItem1201.getFuel(jetpackTarget);
                int room = 30_000 - curFuel;
                if (room <= 0) return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
                boolean uni = isUniversalCell(stack);
                if (!uni && curFuel > 30_000 - (mb / 2)) return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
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
                                com.ic2port.fabric.v114.util.Misc116.offerOrDrop(user.inventory, rem);
                            }
                        } else {
                            stack.decrement(1);
                            Item emptyCell = ModItems1201.byId("empty_cell");
                            if (emptyCell != null) com.ic2port.fabric.v114.util.Misc116.offerOrDrop(user.inventory, new ItemStack(emptyCell));
                        }
                    }
                }
                return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
            }
        }
        if (!isFillableEmptyCell(stack)) return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
        HitResult rawHit = rayTrace(world, user, RayTraceContext.FluidHandling.SOURCE_ONLY);
        if (rawHit.getType() != HitResult.Type.BLOCK) return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
        BlockHitResult hit = (BlockHitResult) rawHit;
        BlockPos pos = hit.getBlockPos();
        if (!user.canModifyWorld() || !world.canPlayerModifyAt(user, pos)) return new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack);
        net.minecraft.fluid.FluidState fluidState = world.getFluidState(pos);
        if (!fluidState.isStill() || fluidState.isEmpty()
                || !(world.getBlockState(pos).getBlock() instanceof FluidDrainable)) return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
        if (!world.isClient) {
            if (!canModifyBlockEvent(world, user, pos)) {
                return new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack);
            }
            FluidVariant picked = FluidVariant.of(fluidState.getFluid());
            if (!playerIsCreative(user) && !drainSourceBlock(world, pos)) {
                return new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack);
            }
            if (!playerIsCreative(user) && stack.getCount() == 1 && !com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"))) {
                if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("universal_fluid_cell")) || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("fluid_cell"))) {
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
                com.ic2port.fabric.v114.util.Misc116.offerOrDrop(user.inventory, filled);
            }
            world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 0.7f, 1.0f);
            user.getItemCooldownManager().set(this, 4);
        }
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        PlayerEntity player = context.getPlayer();
        ItemStack stack = context.getStack();
        Hand hand = context.getHand();
        FluidVariant heldFluid = fluid(stack);
        if (player != null && player.isSneaking() && !heldFluid.isBlank()
                && "ic2port:biogas".equals(Reg119.FLUID.getId(heldFluid.getFluid()).toString())
                && !resolveFuelJetpackTarget(player, hand).isEmpty()) {
            TypedActionResult<ItemStack> refuelRes = use(world, player, hand);
            if (com.ic2port.fabric.v114.util.Misc116.isAccepted(refuelRes.getResult())) return refuelRes.getResult();
        }
        boolean fillable = isFillableEmptyCell(stack);
        if (world.isClient) {
            if (FluidStorage.SIDED.find(world, pos, context.getSide()) != null) {
                return (!heldFluid.isBlank() || fillable) ? ActionResult.SUCCESS : ActionResult.PASS;
            }
            if (fillable && world.getFluidState(pos).isStill() && !world.getFluidState(pos).isEmpty()) return ActionResult.SUCCESS;
            return heldFluid.isBlank() ? ActionResult.PASS : ActionResult.SUCCESS;
        }
        if (player != null && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, world.getBlockState(pos), world.getBlockEntity(pos))) return ActionResult.FAIL;

        Storage<FluidVariant> storage = FluidStorage.SIDED.find(world, pos, context.getSide());
        if (storage != null) {
            if (!heldFluid.isBlank() || fillable) {
                boolean wasEmpty = heldFluid.isBlank();
                if (transfer(stack, storage, player, hand)) {
                    world.playSound(null, pos,
                            wasEmpty ? SoundEvents.ITEM_BUCKET_FILL : SoundEvents.ITEM_BUCKET_EMPTY,
                            SoundCategory.BLOCKS, 0.6f, 1.0f);
                    if (player != null) player.getItemCooldownManager().set(this, 4);
                    return ActionResult.SUCCESS;
                }
                return ActionResult.PASS;
            }
            return ActionResult.PASS;
        }

        BlockState state = world.getBlockState(pos);
        if (fillable && state.getFluidState().isStill() && !state.getFluidState().isEmpty()
                && state.getBlock() instanceof FluidDrainable
                && (player == null || player.canModifyWorld())) {
            if (!canModifyBlockEvent(world, player, pos)) {
                return ActionResult.FAIL;
            }
            FluidVariant picked = FluidVariant.of(state.getFluidState().getFluid());
            if (!playerIsCreative(player) && !drainSourceBlock(world, pos)) {
                return ActionResult.FAIL;
            }
            if (!playerIsCreative(player) && stack.getCount() == 1 && !com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"))) {
                if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("universal_fluid_cell")) || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("fluid_cell"))) {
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
                com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, filled);
            }
            world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 0.7f, 1.0f);
            return ActionResult.SUCCESS;
        }

        BlockPos placePos = state.getMaterial().isReplaceable() ? pos : pos.offset(context.getSide());
        net.minecraft.fluid.FluidState existingFluid = world.getFluidState(placePos);
        boolean sameStillSource = existingFluid.isStill() && existingFluid.getFluid() == heldFluid.getFluid();
        if (!heldFluid.isBlank() && amountMb(stack) >= 1000 && world.getBlockState(placePos).getMaterial().isReplaceable()
                && !sameStillSource
                && (player == null || (player.canModifyWorld() && world.canPlayerModifyAt(player, placePos)))) {
            String fPath = Reg119.FLUID.getId(heldFluid.getFluid()).getPath();
            if ("air".equals(fPath) || "steam".equals(fPath) || "superheated_steam".equals(fPath)
                    || "biogas".equals(fPath) || "hydrogen".equals(fPath)
                    || "oxygen".equals(fPath) || "methane".equals(fPath) || "weed_ex".equals(fPath)) {
                return ActionResult.PASS;
            }
            if (!canModifyBlockEvent(world, player, placePos)) {
                return ActionResult.FAIL;
            }
            if (com.ic2port.fabric.v114.util.Misc116.isOf(heldFluid, Fluids.WATER) && world.getDimension().doesWaterVaporize()) {
                world.playSound(null, placePos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.5f, 1.5f);
                emptyOneCell(stack, player, hand);
                return ActionResult.SUCCESS;
            }
            BlockState fluidBlock = heldFluid.getFluid().getDefaultState().getBlockState();
            if (!fluidBlock.isAir()) {
                if (!world.setBlockState(placePos, fluidBlock)) return ActionResult.FAIL;
                world.playSound(null, placePos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.7f, 1.0f);
                emptyOneCell(stack, player, hand);
                return ActionResult.SUCCESS;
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
                for (StorageView<FluidVariant> view : com.ic2port.fabric.v114.util.Fluid119.views(storage, transaction)) {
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
                                com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, filled);
                            }
                            return true;
                        }
                    } else if (player != null && storage.extract(candidate, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET) {
                        transaction.commit();
                        if (player != null) {
                            ItemStack filled = filledCell(candidate);
                            if (!playerIsCreative(player)) stack.decrement(1);
                            com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, filled);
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
                            com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, updated);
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
            ItemStack emptied = com.ic2port.fabric.v114.util.Misc119.copyWithCount(stack, 1);
            clearFluid(emptied);
            stack.decrement(1);
            if (player != null) com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, emptied);
            return;
        }
        stack.decrement(1);
        if (player != null && empty != null) {
            com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, new ItemStack(empty));
        }
    }

    private static boolean playerIsCreative(PlayerEntity player) {
        return player != null && player.abilities.creativeMode;
    }
}
