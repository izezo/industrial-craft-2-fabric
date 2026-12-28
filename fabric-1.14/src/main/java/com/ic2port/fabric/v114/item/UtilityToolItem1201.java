package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v114.special.ExplosiveBlock1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.container.GenericContainer;
import net.minecraft.container.ContainerType;
import net.minecraft.container.SimpleNamedContainerFactory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.GeneratorNode;
import com.ic2port.core.energy.SteamBoilerState;
import com.ic2port.core.energy.StorageNode;
import com.ic2port.core.energy.TransformerNode;
import com.ic2port.core.reactor.ReactorNode;
import com.ic2port.core.recipe.MultiOutputMachineNode;
import com.ic2port.core.recipe.ProcessingMachineNode;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.energy.CableBlock1201;
import com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201;
import net.minecraft.block.Block;
import net.minecraft.container.SlotActionType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Shared implementation for IC2 utility tools:
 * OD/OV Ore Scanners, EU-Reader, Toolbox, and Dynamite-O-Mote remote.
 */
public final class UtilityToolItem1201 extends ChargeableItem1201 {
    public enum Kind { OD_SCANNER, OV_SCANNER, EU_READER, TOOLBOX, DYNAMITE_REMOTE }

    private final Kind kind;

    public UtilityToolItem1201(Kind kind, Settings settings, long capacity) {
        super(settings.maxCount(1), capacity);
        this.kind = kind;
    }

    public Kind kind() { return kind; }

    /** Tools that inspect or remotely trigger blocks without opening their screen. */
    public static boolean isBlockBypassTool(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() instanceof UtilityToolItem1201) { UtilityToolItem1201 u = (UtilityToolItem1201) (stack.getItem()); 
            return u.kind == Kind.EU_READER || u.kind == Kind.DYNAMITE_REMOTE;
        }
        return stack.getItem() instanceof DiagnosticMeterItem1201
                && (((DiagnosticMeterItem1201) stack.getItem()).kind() == DiagnosticMeterItem1201.Kind.THERMOMETER
                || ((DiagnosticMeterItem1201) stack.getItem()).kind() == DiagnosticMeterItem1201.Kind.WIND_METER);
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (kind == Kind.EU_READER) return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
        if (world.isClient) return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
        if (kind == Kind.OD_SCANNER || kind == Kind.OV_SCANNER) {
            int radius = kind == Kind.OV_SCANNER ? 4 : 2;
            long cost = kind == Kind.OV_SCANNER ? 250 : 50;
            if (charge(stack) < cost) {
                user.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.scanner_needs_eu", cost), true);
                return new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack);
            }
            extract(stack, cost);
            Map<Block, Integer> oreCounts = scanOreBreakdown(world, user.getBlockPos(), radius);
            int ores = oreCounts.values().stream().mapToInt(Integer::intValue).sum();
            world.playSound(null, user.getBlockPos(), ModSounds1201.OD_SCANNER,
                    SoundCategory.PLAYERS, 0.7f, 1.0f);
            int span = radius * 2 + 1;
            Text msg = com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.scanner_result",
                    kind == Kind.OV_SCANNER ? "OV" : "OD", span, span, ores);
            if (!oreCounts.isEmpty()) {
                List<Map.Entry<Block, Integer>> top = oreCounts.entrySet().stream()
                        .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                        .limit(3).collect(java.util.stream.Collectors.toList());
                msg.append(com.ic2port.fabric.v114.util.Text119.literal(" ("));
                for (int i = 0; i < top.size(); i++) {
                    if (i > 0) msg.append(com.ic2port.fabric.v114.util.Text119.literal(", "));
                    msg.append(com.ic2port.fabric.v114.util.Misc116.nameOf(top.get(i).getKey())).append(com.ic2port.fabric.v114.util.Text119.literal(" x" + top.get(i).getValue()));
                }
                msg.append(com.ic2port.fabric.v114.util.Text119.literal(")"));
            }
            user.addChatMessage(msg, true);
            user.getItemCooldownManager().set(this, 10);
            return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
        }
        if (kind == Kind.TOOLBOX) {
            BasicInventory inv = loadToolbox(stack, user);
            user.openContainer(new SimpleNamedContainerFactory(
                    (syncId, playerInv, p) -> new GenericContainer(
                            ContainerType.GENERIC_9X1, syncId, playerInv, inv, 1) {
                        @Override
                        public boolean canUse(PlayerEntity player) {
                            return player != null && player.isAlive()
                                    && (player.getMainHandStack() == stack || player.getOffHandStack() == stack);
                        }

                        @Override
                        public ItemStack onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity clicker) {
                            if (actionType == SlotActionType.SWAP) {
                                ItemStack swapped = ItemStack.EMPTY;
                                if (button >= 0 && button < 9) swapped = playerInv.getInvStack(button);
                                else if (button == 40) swapped = clicker.getOffHandStack();
                                if (swapped == stack || (swapped.getItem() instanceof UtilityToolItem1201 && ((UtilityToolItem1201) swapped.getItem()).kind == Kind.TOOLBOX)
                                        || (slotIndex < 9 && !swapped.isEmpty() && net.minecraft.block.Block.getBlockFromItem(swapped.getItem()) instanceof net.minecraft.block.ShulkerBoxBlock)) {
                                    return ItemStack.EMPTY;
                                }
                            }
                            if (slotIndex >= 0 && slotIndex < this.slots.size() && this.slots.get(slotIndex).getStack() == stack) {
                                return ItemStack.EMPTY;
                            }
                            if (actionType == SlotActionType.QUICK_CRAFT) {
                                ItemStack cursor = clicker.inventory.getCursorStack();
                                if (!cursor.isEmpty() && ((cursor.getItem() instanceof UtilityToolItem1201 && ((UtilityToolItem1201) (cursor.getItem())).kind == Kind.TOOLBOX)
                                        || net.minecraft.block.Block.getBlockFromItem(cursor.getItem()) instanceof net.minecraft.block.ShulkerBoxBlock)) {
                                    return ItemStack.EMPTY;
                                }
                            }
                            if (slotIndex >= 0 && slotIndex < 9) {
                                ItemStack cursor = clicker.inventory.getCursorStack();
                                if (!cursor.isEmpty() && ((cursor.getItem() instanceof UtilityToolItem1201 && ((UtilityToolItem1201) (cursor.getItem())).kind == Kind.TOOLBOX)
                                        || net.minecraft.block.Block.getBlockFromItem(cursor.getItem()) instanceof net.minecraft.block.ShulkerBoxBlock)) {
                                    return ItemStack.EMPTY;
                                }
                            }
                            return super.onSlotClick(slotIndex, button, actionType, clicker);
                        }

                        @Override
                        public ItemStack transferSlot(PlayerEntity player, int index) {
                            if (index >= 9 && index < this.slots.size()) {
                                ItemStack s = this.slots.get(index).getStack();
                                if (s == stack || (s.getItem() instanceof UtilityToolItem1201 && ((UtilityToolItem1201) s.getItem()).kind == Kind.TOOLBOX)
                                        || (!s.isEmpty() && net.minecraft.block.Block.getBlockFromItem(s.getItem()) instanceof net.minecraft.block.ShulkerBoxBlock)) {
                                    return ItemStack.EMPTY;
                                }
                            }
                            return super.transferSlot(player, index);
                        }
                    },
                    com.ic2port.fabric.v114.util.Text119.translatable("item.ic2port.tool_box")));
            return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
        }
        if (kind == Kind.DYNAMITE_REMOTE) {
            int triggered = triggerRemote(world, user, stack);
            user.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable(triggered > 0
                    ? "message.ic2port.remote_detonated" : "message.ic2port.remote_unlinked"), true);
            if (triggered > 0) user.getItemCooldownManager().set(this, 10);
            return triggered > 0 ? new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack) : new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack);
        }
        return super.use(world, user, hand);
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        PlayerEntity player = context.getPlayer();
        if (world.isClient) {
            if (kind == Kind.EU_READER) {
                return (world.getBlockState(pos).getBlock() instanceof CableBlock1201
                        || world.getBlockEntity(pos) instanceof EnergyNodeProvider1201)
                        ? ActionResult.SUCCESS : ActionResult.PASS;
            }
            if (kind == Kind.DYNAMITE_REMOTE) {
                return world.getBlockState(pos).getBlock() instanceof ExplosiveBlock1201
                        ? ActionResult.SUCCESS : ActionResult.PASS;
            }
            return ActionResult.PASS;
        }
        if (kind == Kind.EU_READER) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof CableBlock1201) { CableBlock1201 cable = (CableBlock1201) (state.getBlock()); 
                if (player != null) {
                    com.ic2port.core.energy.CableSpec spec = cable.spec();
                    String lossFmt = spec.lossPerBlockMilliEu() < 100L ? "%.3f" : "%.2f";
                    player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.eu_reader_cable",
                            spec.tier().name(), spec.packetSize(),
                            String.format(Locale.ROOT, lossFmt, spec.lossPerBlockMilliEu() / 1000.0)), true);
                }
                return ActionResult.SUCCESS;
            }
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof GeneratorBlockEntity1201 && ((GeneratorBlockEntity1201) (be)).isNonEuBlock()) { GeneratorBlockEntity1201 gen = (GeneratorBlockEntity1201) (be); 
                if (player != null) {
                    if ("steam_generator".equals(gen.spec().id())) {
                        player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.thermometer_boiler",
                                gen.properties().get(5),
                                gen.boiler().calcification() * 100 / SteamBoilerState.MAX_CALCIFICATION), true);
                    } else if (gen.heatNode().buffer() > 0 || gen.spec().id().contains("heat")) {
                        player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.thermometer_machine", gen.heatNode().buffer()), true);
                    } else {
                        player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.eu_reader_kinetic", gen.kineticNode().buffer()), true);
                    }
                }
                return ActionResult.SUCCESS;
            }
            if (be instanceof EnergyNodeProvider1201) { EnergyNodeProvider1201 provider = (EnergyNodeProvider1201) (be); 
                com.ic2port.core.energy.EnergyNode node = provider.energyNode();
                if (player != null) {
                    Text msg = com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.eu_reader",
                            node.tier().name(), node.packetLimit());
                    long stored = -1L, cap = -1L;
                    if (node instanceof BufferedEnergyNode) { BufferedEnergyNode buffered = (BufferedEnergyNode) (node); 
                        stored = buffered.buffer().stored(); cap = buffered.buffer().capacity();
                    } else if (node instanceof com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201.BufferedEnergyNode) {
                        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201.BufferedEnergyNode lb = (com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201.BufferedEnergyNode) node;
                        stored = lb.stored(); cap = lb.capacity();
                    } else if (node instanceof MinerBlockEntity1201.BufferedEnergyNode) { MinerBlockEntity1201.BufferedEnergyNode mb = (MinerBlockEntity1201.BufferedEnergyNode) (node); 
                        stored = mb.stored(); cap = mb.capacity();
                    } else if (node instanceof StorageNode) { StorageNode sn = (StorageNode) (node); 
                        stored = sn.buffer().stored(); cap = sn.buffer().capacity();
                    } else if (node instanceof TransformerNode) { TransformerNode tn = (TransformerNode) (node); 
                        stored = tn.buffer().stored(); cap = tn.buffer().capacity();
                    } else if (node instanceof GeneratorNode) { GeneratorNode gn = (GeneratorNode) (node); 
                        stored = gn.available(); cap = gn.capacity();
                    } else if (node instanceof ProcessingMachineNode) { ProcessingMachineNode pm = (ProcessingMachineNode) (node); 
                        stored = pm.storedEnergy(); cap = pm.energyCapacity();
                    } else if (node instanceof MultiOutputMachineNode) { MultiOutputMachineNode mm = (MultiOutputMachineNode) (node); 
                        stored = mm.storedEnergy(); cap = mm.energyCapacity();
                    } else if (node instanceof ReactorNode) { ReactorNode rn = (ReactorNode) (node); 
                        stored = rn.stored(); cap = rn.bufferCapacity();
                    }
                    if (cap >= 0L) {
                        msg.append(com.ic2port.fabric.v114.util.Text119.literal(" (" + stored + "/" + cap + " EU)"));
                    }
                    player.addChatMessage(msg, true);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        }
        if (kind == Kind.DYNAMITE_REMOTE && world.getBlockState(pos).getBlock() instanceof ExplosiveBlock1201) {
            if (player != null && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos)) {
                return ActionResult.FAIL;
            }
            linkTarget(context.getStack(), world, pos);
            if (player != null) player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.remote_linked", com.ic2port.fabric.v114.util.Misc116.shortPos(pos)), true);
            return ActionResult.SUCCESS;
        }
        return super.useOnBlock(context);
    }

    public static int scanOres(World world, BlockPos center, int radius) {
        return scanOreBreakdown(world, center, radius).values().stream().mapToInt(Integer::intValue).sum();
    }

    public static Map<Block, Integer> scanOreBreakdown(World world, BlockPos center, int radius) {
        Map<Block, Integer> counts = new HashMap<>();
        int bottom = 0;
        int startY = Math.min(center.getY(), 255);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int y = startY; y >= bottom; y--) {
                    BlockPos p = new BlockPos(center.getX() + dx, y, center.getZ() + dz);
                    if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p)) break;
                    BlockState bs = world.getBlockState(p);
                    if (MinerBlockEntity1201.isMineableOre(bs)) {
                        counts.merge(bs.getBlock(), 1, Integer::sum);
                    }
                }
            }
        }
        return counts;
    }

    public static void linkTarget(ItemStack stack, BlockPos pos) {
        linkTarget(stack, null, pos);
    }

    public static void linkTarget(ItemStack stack, World world, BlockPos pos) {
        CompoundTag nbt = stack.getOrCreateTag();
        String dimId = world != null ? String.valueOf(net.minecraft.world.dimension.DimensionType.getId(world.getDimension().getType())) : "";
        ListTag coords = nbt.getList("coords", 10);
        for (int i = 0; i < coords.size(); i++) {
            CompoundTag c = coords.getCompound(i);
            if (c.getInt("x") == pos.getX() && c.getInt("y") == pos.getY() && c.getInt("z") == pos.getZ()
                    && dimId.equals(c.getString("dim"))) {
                return;
            }
        }
        if (coords.size() >= 64) return;
        CompoundTag entry = new CompoundTag();
        entry.putInt("x", pos.getX());
        entry.putInt("y", pos.getY());
        entry.putInt("z", pos.getZ());
        if (!dimId.isEmpty()) entry.putString("dim", dimId);
        coords.add(entry);
        nbt.put("coords", coords);
        nbt.putInt("linkX", pos.getX());
        nbt.putInt("linkY", pos.getY());
        nbt.putInt("linkZ", pos.getZ());
        if (!dimId.isEmpty()) nbt.putString("linkDim", dimId);
        nbt.putBoolean("linked", true);
    }

    public static int triggerRemote(World world, ItemStack stack) {
        return triggerRemote(world, null, stack);
    }

    public static int triggerRemote(World world, PlayerEntity player, ItemStack stack) {
        CompoundTag nbt = stack.getTag();
        if (nbt == null) return 0;
        String curDim = String.valueOf(net.minecraft.world.dimension.DimensionType.getId(world.getDimension().getType()));
        int detonated = 0;
        if (nbt.contains("coords", 9)) {
            ListTag coords = nbt.getList("coords", 10);
            ListTag remaining = new ListTag();
            for (int i = 0; i < coords.size(); i++) {
                CompoundTag entry = coords.getCompound(i);
                String entryDim = entry.getString("dim");
                if (!entryDim.isEmpty() && !entryDim.equals(curDim)) {
                    remaining.add(entry);
                    continue;
                }
                BlockPos target = new BlockPos(entry.getInt("x"), entry.getInt("y"), entry.getInt("z"));
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, target)) {
                    remaining.add(entry);
                    continue;
                }
                BlockState state = world.getBlockState(target);
                if (player != null && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                        world, player, target, state, world.getBlockEntity(target))) {
                    remaining.add(entry);
                    continue;
                }
                if (state.getBlock() instanceof ExplosiveBlock1201 && ((ExplosiveBlock1201) (state.getBlock())).prime(world, target, false, player)) { ExplosiveBlock1201 exp = (ExplosiveBlock1201) (state.getBlock()); 
                    detonated++;
                }
            }
            if (remaining.isEmpty()) {
                nbt.remove("coords");
                nbt.remove("linked");
                nbt.remove("linkX");
                nbt.remove("linkY");
                nbt.remove("linkZ");
                nbt.remove("linkDim");
            } else {
                nbt.put("coords", remaining);
            }
            return detonated;
        }
        if (!nbt.getBoolean("linked")) return 0;
        if (nbt.contains("linkDim") && !nbt.getString("linkDim").equals(curDim)) {
            return 0;
        }
        BlockPos target = new BlockPos(nbt.getInt("linkX"), nbt.getInt("linkY"), nbt.getInt("linkZ"));
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, target)) return 0;
        BlockState state = world.getBlockState(target);
        if (player != null && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                world, player, target, state, world.getBlockEntity(target))) {
            return 0;
        }
        if (state.getBlock() instanceof ExplosiveBlock1201 && ((ExplosiveBlock1201) (state.getBlock())).prime(world, target, false, player)) { ExplosiveBlock1201 exp = (ExplosiveBlock1201) (state.getBlock()); 
            nbt.remove("linked");
            return 1;
        }
        return 0;
    }

    public static BasicInventory loadToolbox(ItemStack stack, PlayerEntity user) {
        BasicInventory inv = new BasicInventory(9) {
            @Override public void markDirty() {
                super.markDirty();
                boolean any = false;
                ListTag list = new ListTag();
                for (int i = 0; i < getInvSize(); i++) {
                    ItemStack st = getInvStack(i);
                    if (!st.isEmpty()) any = true;
                    list.add(st.isEmpty() ? new CompoundTag() : st.toTag(new CompoundTag()));
                }
                if (any) {
                    stack.getOrCreateTag().put("toolbox", list);
                } else if (stack.getTag() != null) {
                    stack.getTag().remove("toolbox");
                    if (stack.getTag().isEmpty()) stack.setTag(null);
                }
            }
        };
        ListTag list = stack.getOrCreateTag().getList("toolbox", 10);
        for (int i = 0; i < Math.min(9, list.size()); i++) {
            if (!list.getCompound(i).isEmpty()) inv.setInvStack(i, ItemStack.fromTag(list.getCompound(i)));
        }
        return inv;
    }

    public boolean isItemBarVisible(ItemStack stack) {
        return capacity() > 0;
    }
}
