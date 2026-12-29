package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.ModItems1201;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.List;

/** Single-use/universal 1,000 mB cell that transfers fluids transactionally with tanks. */
public final class FluidCellItem1201 extends Item {
    private static final String FLUID_KEY = "fluidId";
    private static final String AMOUNT_KEY = "fluidMb";
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;

    public FluidCellItem1201() { this(64); }

    public FluidCellItem1201(int maxCount) { super(new Item.Properties().stacksTo(maxCount)); }

    public FluidCellItem1201(int maxCount, Item.Properties settings) { super(settings.stacksTo(maxCount)); }

    public static boolean isUniversalCell(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(ModItems1201.byId("universal_fluid_cell"))
                || stack.is(ModItems1201.byId("fluid_cell"));
    }

    public static int amountMb(ItemStack stack) {
        if (stack == null || stack.isEmpty() || fluid(stack).isBlank()) return 0;
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
        if (nbt != null && nbt.contains(AMOUNT_KEY)) {
            return Math.max(1, Math.min(1000, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, AMOUNT_KEY)));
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
        if (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains(FLUID_KEY)) {
            String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if (!name.endsWith("_cell") || name.equals("empty_cell") || name.equals("fluid_cell")
                    || name.equals("universal_fluid_cell")) return FluidVariant.blank();
            String fluid = name.substring(0, name.length() - 5);
            if (fluid.equals("water")) return FluidVariant.of(Fluids.WATER);
            if (fluid.equals("lava")) return FluidVariant.of(Fluids.LAVA);
            if (fluid.equals("cf")) fluid = "construction_foam";
            else if (fluid.equals("compressed_air")) fluid = "air";
            else if (fluid.equals("biofuel")) fluid = "biogas";
            var defaultId = Identifier.fromNamespaceAndPath("ic2port", fluid);
            return BuiltInRegistries.FLUID.containsKey(defaultId) ? FluidVariant.of(BuiltInRegistries.FLUID.getValue(defaultId)) : FluidVariant.blank();
        }
        Identifier id = Identifier.tryParse(
                com.ic2port.fabric.v26.util.Nbt121.getString(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), FLUID_KEY));
        if (id == null || !BuiltInRegistries.FLUID.containsKey(id)) return FluidVariant.blank();
        return FluidVariant.of(BuiltInRegistries.FLUID.getValue(id));
    }

    public static void setFluid(ItemStack stack, FluidVariant variant) {
        if (variant.isBlank()) {
            // Explicitly empty overrides a named filled cell's initial contents.
            com.ic2port.fabric.v26.util.ItemNbt1206.update(stack, nbt -> {
                nbt.putString(FLUID_KEY, "");
                nbt.remove(AMOUNT_KEY);
            });
            return;
        }
        com.ic2port.fabric.v26.util.ItemNbt1206.update(stack, nbt -> {
            nbt.putString(FLUID_KEY, BuiltInRegistries.FLUID.getKey(variant.getFluid()).toString());
            nbt.remove(AMOUNT_KEY);
        });
    }

    public static void setFluid(ItemStack stack, FluidVariant variant, int mb) {
        if (variant == null || variant.isBlank() || mb <= 0) {
            clearFluid(stack);
            return;
        }
        int clamped = Math.max(1, Math.min(1000, mb));
        com.ic2port.fabric.v26.util.ItemNbt1206.update(stack, nbt -> {
            nbt.putString(FLUID_KEY, BuiltInRegistries.FLUID.getKey(variant.getFluid()).toString());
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
            com.ic2port.fabric.v26.util.ItemNbt1206.update(stack, nbt -> {
                nbt.remove(FLUID_KEY);
                nbt.remove(AMOUNT_KEY);
            });
        } else {
            setFluid(stack, FluidVariant.blank());
        }
    }

    private static boolean canModifyBlockEvent(Level world, Player player, BlockPos pos) {
        return player == null || com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos);
    }

    private static boolean drainSourceBlock(Level world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BucketPickup drainable
                && !(state.getBlock() instanceof LiquidBlock)) {
            return !drainable.pickupBlock(null, world, pos, state).isEmpty();
        }
        return world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    public static ItemStack filledCell(FluidVariant variant) {
        if (variant == null || variant.isBlank()) return ItemStack.EMPTY;
        String path = BuiltInRegistries.FLUID.getKey(variant.getFluid()).getPath();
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

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        FluidVariant variant = fluid(stack);
        if (!variant.isBlank()) {
            Component fluidName = variant.getFluid().defaultFluidState().createLegacyBlock().getBlock().getName();
            int mb = amountMb(stack);
            if (mb < 1000) {
                tooltip.add(Component.translatable("tooltip.ic2port.fluid_cell_amount", fluidName, mb));
            } else {
                tooltip.add(Component.translatable("tooltip.ic2port.fluid_cell_mb", fluidName));
            }
        }
    }

    private static boolean isFuelJetpackTarget(ItemStack stack, Item jetpackItem) {
        if (stack.isEmpty()) return false;
        boolean matches = stack.is(jetpackItem)
                || (ElectricArmorItem1201.isJetpackAttached(stack)
                && !ElectricArmorItem1201.isAttachedElectricJetpack(stack));
        return matches && ElectricArmorItem1201.getFuel(stack) < 30_000;
    }

    private static ItemStack resolveFuelJetpackTarget(Player user, InteractionHand hand) {
        Item jetpackItem = ModItems1201.byId("jetpack");
        if (jetpackItem == null) return ItemStack.EMPTY;
        ItemStack chest = user.getItemBySlot(EquipmentSlot.CHEST);
        if (isFuelJetpackTarget(chest, jetpackItem)) return chest;
        ItemStack other = user.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (isFuelJetpackTarget(other, jetpackItem)) return other;
        return ItemStack.EMPTY;
    }

    public static boolean isFillableEmptyCell(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof FluidCellItem1201)) return false;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return ("empty_cell".equals(path) || "fluid_cell".equals(path) || "universal_fluid_cell".equals(path))
                && fluid(stack).isBlank();
    }

    @Override public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        FluidVariant cellFluid = fluid(stack);
        if (user.isShiftKeyDown() && !cellFluid.isBlank()
                && "ic2port:biogas".equals(BuiltInRegistries.FLUID.getKey(cellFluid.getFluid()).toString())) {
            ItemStack jetpackTarget = resolveFuelJetpackTarget(user, hand);
            if (!jetpackTarget.isEmpty()) {
                int mb = amountMb(stack);
                if (mb <= 0) return com.ic2port.fabric.v26.util.Res121.pass(stack);
                int curFuel = ElectricArmorItem1201.getFuel(jetpackTarget);
                int room = 30_000 - curFuel;
                if (room <= 0) return com.ic2port.fabric.v26.util.Res121.pass(stack);
                boolean uni = isUniversalCell(stack);
                if (!uni && curFuel > 30_000 - (mb / 2)) return com.ic2port.fabric.v26.util.Res121.pass(stack);
                int used = uni ? Math.min(mb, room) : mb;
                if (!world.isClientSide()) {
                    ElectricArmorItem1201.addFuel(jetpackTarget, used);
                    if (!playerIsCreative(user)) {
                        if (uni) {
                            int left = mb - used;
                            if (stack.getCount() == 1) {
                                if (left > 0) setFluid(stack, cellFluid, left);
                                else clearFluid(stack);
                            } else {
                                stack.shrink(1);
                                ItemStack rem = new ItemStack(stack.getItem());
                                if (left > 0) setFluid(rem, cellFluid, left);
                                com.ic2port.fabric.v26.util.World121.giveBack(user, rem);
                            }
                        } else {
                            stack.shrink(1);
                            Item emptyCell = ModItems1201.byId("empty_cell");
                            if (emptyCell != null) com.ic2port.fabric.v26.util.World121.giveBack(user, new ItemStack(emptyCell));
                        }
                    }
                }
                return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
            }
        }
        if (!isFillableEmptyCell(stack)) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        BlockHitResult hit = getPlayerPOVHitResult(world, user, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        BlockPos pos = hit.getBlockPos();
        if (!user.mayBuild() || !world.mayInteract(user, pos)) return com.ic2port.fabric.v26.util.Res121.fail(stack);
        var fluidState = world.getFluidState(pos);
        if (!fluidState.isSource() || fluidState.isEmpty()
                || !(world.getBlockState(pos).getBlock() instanceof BucketPickup)) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        if (!world.isClientSide()) {
            if (!canModifyBlockEvent(world, user, pos)) {
                return com.ic2port.fabric.v26.util.Res121.fail(stack);
            }
            FluidVariant picked = FluidVariant.of(fluidState.getType());
            if (!playerIsCreative(user) && !drainSourceBlock(world, pos)) {
                return com.ic2port.fabric.v26.util.Res121.fail(stack);
            }
            if (!playerIsCreative(user) && stack.getCount() == 1 && !stack.is(ModItems1201.byId("empty_cell"))) {
                if (stack.is(ModItems1201.byId("universal_fluid_cell")) || stack.is(ModItems1201.byId("fluid_cell"))) {
                    setFluid(stack, picked);
                } else {
                    user.setItemInHand(hand, filledCell(picked));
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
                if (!playerIsCreative(user)) stack.shrink(1);
                com.ic2port.fabric.v26.util.World121.giveBack(user, filled);
            }
            world.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.7f, 1.0f);
            user.getCooldowns().addCooldown(user.getItemInHand(hand), 4);
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        InteractionHand hand = context.getHand();
        FluidVariant heldFluid = fluid(stack);
        if (player != null && player.isShiftKeyDown() && !heldFluid.isBlank()
                && "ic2port:biogas".equals(BuiltInRegistries.FLUID.getKey(heldFluid.getFluid()).toString())
                && !resolveFuelJetpackTarget(player, hand).isEmpty()) {
            net.minecraft.world.InteractionResult refuelRes = use(world, player, hand);
            if (refuelRes.consumesAction()) return refuelRes;
        }
        boolean fillable = isFillableEmptyCell(stack);
        if (world.isClientSide()) {
            if (FluidStorage.SIDED.find(world, pos, context.getClickedFace()) != null) {
                return (!heldFluid.isBlank() || fillable) ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            if (fillable && world.getFluidState(pos).isSource() && !world.getFluidState(pos).isEmpty()) return InteractionResult.SUCCESS;
            return heldFluid.isBlank() ? InteractionResult.PASS : InteractionResult.SUCCESS;
        }
        if (player != null && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, world.getBlockState(pos), world.getBlockEntity(pos))) return InteractionResult.FAIL;

        Storage<FluidVariant> storage = FluidStorage.SIDED.find(world, pos, context.getClickedFace());
        if (storage != null) {
            if (!heldFluid.isBlank() || fillable) {
                boolean wasEmpty = heldFluid.isBlank();
                if (transfer(stack, storage, player, hand)) {
                    world.playSound(null, pos,
                            wasEmpty ? SoundEvents.BUCKET_FILL : SoundEvents.BUCKET_EMPTY,
                            SoundSource.BLOCKS, 0.6f, 1.0f);
                    if (player != null) player.getCooldowns().addCooldown(stack, 4);
                    return InteractionResult.CONSUME;
                }
                return InteractionResult.PASS;
            }
            return InteractionResult.PASS;
        }

        BlockState state = world.getBlockState(pos);
        if (fillable && state.getFluidState().isSource() && !state.getFluidState().isEmpty()
                && state.getBlock() instanceof BucketPickup
                && (player == null || player.mayBuild())) {
            if (!canModifyBlockEvent(world, player, pos)) {
                return InteractionResult.FAIL;
            }
            FluidVariant picked = FluidVariant.of(state.getFluidState().getType());
            if (!playerIsCreative(player) && !drainSourceBlock(world, pos)) {
                return InteractionResult.FAIL;
            }
            if (!playerIsCreative(player) && stack.getCount() == 1 && !stack.is(ModItems1201.byId("empty_cell"))) {
                if (stack.is(ModItems1201.byId("universal_fluid_cell")) || stack.is(ModItems1201.byId("fluid_cell"))) {
                    setFluid(stack, picked);
                } else if (player != null) {
                    player.setItemInHand(hand, filledCell(picked));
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
                if (!playerIsCreative(player)) stack.shrink(1);
                com.ic2port.fabric.v26.util.World121.giveBack(player, filled);
            }
            world.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.7f, 1.0f);
            return InteractionResult.CONSUME;
        }

        BlockPos placePos = state.canBeReplaced() ? pos : pos.relative(context.getClickedFace());
        var existingFluid = world.getFluidState(placePos);
        boolean sameStillSource = existingFluid.isSource() && existingFluid.getType() == heldFluid.getFluid();
        if (!heldFluid.isBlank() && amountMb(stack) >= 1000 && world.getBlockState(placePos).canBeReplaced()
                && !sameStillSource
                && (player == null || (player.mayBuild() && world.mayInteract(player, placePos)))) {
            String fPath = BuiltInRegistries.FLUID.getKey(heldFluid.getFluid()).getPath();
            if ("air".equals(fPath) || "steam".equals(fPath) || "superheated_steam".equals(fPath)
                    || "biogas".equals(fPath) || "hydrogen".equals(fPath)
                    || "oxygen".equals(fPath) || "methane".equals(fPath) || "weed_ex".equals(fPath)) {
                return InteractionResult.PASS;
            }
            if (!canModifyBlockEvent(world, player, placePos)) {
                return InteractionResult.FAIL;
            }
            if (heldFluid.isOf(Fluids.WATER) && com.ic2port.fabric.v26.util.World121.isUltrawarm(world)) {
                world.playSound(null, placePos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.5f);
                emptyOneCell(stack, player, hand);
                return InteractionResult.CONSUME;
            }
            BlockState fluidBlock = heldFluid.getFluid().defaultFluidState().createLegacyBlock();
            if (!fluidBlock.isAir()) {
                if (!world.setBlockAndUpdate(placePos, fluidBlock)) return InteractionResult.FAIL;
                world.playSound(null, placePos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7f, 1.0f);
                emptyOneCell(stack, player, hand);
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    private boolean transfer(ItemStack stack, Storage<FluidVariant> storage, Player player, InteractionHand hand) {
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
                                if (!playerIsCreative(player)) stack.shrink(1);
                                com.ic2port.fabric.v26.util.World121.giveBack(player, filled);
                            }
                            return true;
                        }
                    } else if (player != null && storage.extract(candidate, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET) {
                        transaction.commit();
                        if (player != null) {
                            ItemStack filled = filledCell(candidate);
                            if (!playerIsCreative(player)) stack.shrink(1);
                            com.ic2port.fabric.v26.util.World121.giveBack(player, filled);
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
                            stack.shrink(1);
                            com.ic2port.fabric.v26.util.World121.giveBack(player, updated);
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

    private static void emptyOneCell(ItemStack stack, Player player, InteractionHand hand) {
        if (playerIsCreative(player)) return;
        Item empty = ModItems1201.byId("empty_cell");
        boolean isUniversal = isUniversalCell(stack);
        if (stack.getCount() == 1) {
            if (isUniversal || empty == null || player == null) {
                clearFluid(stack);
            } else {
                player.setItemInHand(hand, new ItemStack(empty));
            }
            return;
        }
        if (isUniversal) {
            ItemStack emptied = stack.copyWithCount(1);
            clearFluid(emptied);
            stack.shrink(1);
            if (player != null) com.ic2port.fabric.v26.util.World121.giveBack(player, emptied);
            return;
        }
        stack.shrink(1);
        if (player != null && empty != null) {
            com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(empty));
        }
    }

    private static boolean playerIsCreative(Player player) {
        return player != null && player.getAbilities().instabuild;
    }
}
