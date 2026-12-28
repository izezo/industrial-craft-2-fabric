package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v26.special.ExplosiveBlock1201;
import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.GeneratorNode;
import com.ic2port.core.energy.SteamBoilerState;
import com.ic2port.core.energy.StorageNode;
import com.ic2port.core.energy.TransformerNode;
import com.ic2port.core.reactor.ReactorNode;
import com.ic2port.core.recipe.MultiOutputMachineNode;
import com.ic2port.core.recipe.ProcessingMachineNode;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.energy.CableBlock1201;
import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared implementation for IC2 utility tools:
 * OD/OV Ore Scanners, EU-Reader, Toolbox, and Dynamite-O-Mote remote.
 */
public final class UtilityToolItem1201 extends ChargeableItem1201 {
    public enum Kind { OD_SCANNER, OV_SCANNER, EU_READER, TOOLBOX, DYNAMITE_REMOTE }

    private final Kind kind;

    public UtilityToolItem1201(Kind kind, Properties settings, long capacity) {
        super(settings.stacksTo(1), capacity);
        this.kind = kind;
    }

    public Kind kind() { return kind; }

    @Override public boolean canFitInsideContainerItems() { return kind != Kind.TOOLBOX; }

    /** Tools that inspect or remotely trigger blocks without opening their screen. */
    public static boolean isBlockBypassTool(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() instanceof UtilityToolItem1201 u) {
            return u.kind == Kind.EU_READER || u.kind == Kind.DYNAMITE_REMOTE;
        }
        return stack.getItem() instanceof DiagnosticMeterItem1201 d
                && (d.kind() == DiagnosticMeterItem1201.Kind.THERMOMETER
                || d.kind() == DiagnosticMeterItem1201.Kind.WIND_METER);
    }

    @Override public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (kind == Kind.EU_READER) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        if (world.isClientSide()) return com.ic2port.fabric.v26.util.Res121.success(stack);
        if (kind == Kind.OD_SCANNER || kind == Kind.OV_SCANNER) {
            int radius = kind == Kind.OV_SCANNER ? 4 : 2;
            long cost = kind == Kind.OV_SCANNER ? 250 : 50;
            if (charge(stack) < cost) {
                user.sendOverlayMessage(Component.translatable("message.ic2port.scanner_needs_eu", cost));
                return com.ic2port.fabric.v26.util.Res121.fail(stack);
            }
            extract(stack, cost);
            Map<Block, Integer> oreCounts = scanOreBreakdown(world, user.blockPosition(), radius);
            int ores = oreCounts.values().stream().mapToInt(Integer::intValue).sum();
            world.playSound(null, user.blockPosition(), ModSounds1201.OD_SCANNER,
                    SoundSource.PLAYERS, 0.7f, 1.0f);
            int span = radius * 2 + 1;
            MutableComponent msg = Component.translatable("message.ic2port.scanner_result",
                    kind == Kind.OV_SCANNER ? "OV" : "OD", span, span, ores);
            if (!oreCounts.isEmpty()) {
                List<Map.Entry<Block, Integer>> top = oreCounts.entrySet().stream()
                        .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                        .limit(3)
                        .toList();
                msg.append(Component.literal(" ("));
                for (int i = 0; i < top.size(); i++) {
                    if (i > 0) msg.append(Component.literal(", "));
                    msg.append(top.get(i).getKey().getName()).append(Component.literal(" x" + top.get(i).getValue()));
                }
                msg.append(Component.literal(")"));
            }
            user.sendOverlayMessage(msg);
            user.getCooldowns().addCooldown(stack, 10);
            return com.ic2port.fabric.v26.util.Res121.success(stack);
        }
        if (kind == Kind.TOOLBOX) {
            SimpleContainer inv = loadToolbox(stack, user);
            user.openMenu(new SimpleMenuProvider(
                    (syncId, playerInv, p) -> new ChestMenu(
                            MenuType.GENERIC_9x1, syncId, playerInv, inv, 1) {
                        @Override
                        public boolean stillValid(Player player) {
                            return player != null && player.isAlive()
                                    && (player.getMainHandItem() == stack || player.getOffhandItem() == stack);
                        }

                        @Override
                        public void clicked(int slotIndex, int button, ContainerInput actionType, Player clicker) {
                            if (actionType == ContainerInput.SWAP) {
                                ItemStack swapped = ItemStack.EMPTY;
                                if (button >= 0 && button < 9) swapped = playerInv.getItem(button);
                                else if (button == 40) swapped = clicker.getOffhandItem();
                                if (swapped == stack || (swapped.getItem() instanceof UtilityToolItem1201 u && u.kind == Kind.TOOLBOX)
                                        || (slotIndex < 9 && !swapped.isEmpty() && !swapped.getItem().canFitInsideContainerItems())) {
                                    return;
                                }
                            }
                            if (slotIndex >= 0 && slotIndex < this.slots.size() && this.slots.get(slotIndex).getItem() == stack) {
                                return;
                            }
                            if (actionType == ContainerInput.QUICK_CRAFT) {
                                ItemStack cursor = getCarried();
                                if (!cursor.isEmpty() && ((cursor.getItem() instanceof UtilityToolItem1201 u && u.kind == Kind.TOOLBOX)
                                        || !cursor.getItem().canFitInsideContainerItems())) {
                                    return;
                                }
                            }
                            if (slotIndex >= 0 && slotIndex < 9) {
                                ItemStack cursor = getCarried();
                                if (!cursor.isEmpty() && ((cursor.getItem() instanceof UtilityToolItem1201 u && u.kind == Kind.TOOLBOX)
                                        || !cursor.getItem().canFitInsideContainerItems())) {
                                    return;
                                }
                            }
                            super.clicked(slotIndex, button, actionType, clicker);
                        }

                        @Override
                        public ItemStack quickMoveStack(Player player, int index) {
                            if (index >= 9 && index < this.slots.size()) {
                                ItemStack s = this.slots.get(index).getItem();
                                if (s == stack || (s.getItem() instanceof UtilityToolItem1201 u && u.kind == Kind.TOOLBOX)
                                        || (!s.isEmpty() && !s.getItem().canFitInsideContainerItems())) {
                                    return ItemStack.EMPTY;
                                }
                            }
                            return super.quickMoveStack(player, index);
                        }
                    },
                    Component.translatable("item.ic2port.tool_box")));
            return com.ic2port.fabric.v26.util.Res121.success(stack);
        }
        if (kind == Kind.DYNAMITE_REMOTE) {
            int triggered = triggerRemote(world, user, stack);
            user.sendOverlayMessage(Component.translatable(triggered > 0
                    ? "message.ic2port.remote_detonated" : "message.ic2port.remote_unlinked"));
            if (triggered > 0) user.getCooldowns().addCooldown(stack, 10);
            return triggered > 0 ? com.ic2port.fabric.v26.util.Res121.success(stack) : com.ic2port.fabric.v26.util.Res121.fail(stack);
        }
        return super.use(world, user, hand);
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (world.isClientSide()) {
            if (kind == Kind.EU_READER) {
                return (world.getBlockState(pos).getBlock() instanceof CableBlock1201
                        || world.getBlockEntity(pos) instanceof EnergyNodeProvider1201)
                        ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            if (kind == Kind.DYNAMITE_REMOTE) {
                return world.getBlockState(pos).getBlock() instanceof ExplosiveBlock1201
                        ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            return InteractionResult.PASS;
        }
        if (kind == Kind.EU_READER) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof CableBlock1201 cable) {
                if (player != null) {
                    var spec = cable.spec();
                    String lossFmt = spec.lossPerBlockMilliEu() < 100L ? "%.3f" : "%.2f";
                    player.sendOverlayMessage(Component.translatable("message.ic2port.eu_reader_cable",
                            spec.tier().name(), spec.packetSize(),
                            String.format(Locale.ROOT, lossFmt, spec.lossPerBlockMilliEu() / 1000.0)));
                }
                return InteractionResult.CONSUME;
            }
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof GeneratorBlockEntity1201 gen && gen.isNonEuBlock()) {
                if (player != null) {
                    if ("steam_generator".equals(gen.spec().id())) {
                        player.sendOverlayMessage(Component.translatable("message.ic2port.thermometer_boiler",
                                gen.properties().get(5),
                                gen.boiler().calcification() * 100 / SteamBoilerState.MAX_CALCIFICATION));
                    } else if (gen.heatNode().buffer() > 0 || gen.spec().id().contains("heat")) {
                        player.sendOverlayMessage(Component.translatable("message.ic2port.thermometer_machine", gen.heatNode().buffer()));
                    } else {
                        player.sendOverlayMessage(Component.translatable("message.ic2port.eu_reader_kinetic", gen.kineticNode().buffer()));
                    }
                }
                return InteractionResult.CONSUME;
            }
            if (be instanceof EnergyNodeProvider1201 provider) {
                var node = provider.energyNode();
                if (player != null) {
                    MutableComponent msg = Component.translatable("message.ic2port.eu_reader",
                            node.tier().name(), node.packetLimit());
                    long stored = -1L, cap = -1L;
                    if (node instanceof BufferedEnergyNode buffered) {
                        stored = buffered.buffer().stored(); cap = buffered.buffer().capacity();
                    } else if (node instanceof com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201.BufferedEnergyNode lb) {
                        stored = lb.stored(); cap = lb.capacity();
                    } else if (node instanceof MinerBlockEntity1201.BufferedEnergyNode mb) {
                        stored = mb.stored(); cap = mb.capacity();
                    } else if (node instanceof StorageNode sn) {
                        stored = sn.buffer().stored(); cap = sn.buffer().capacity();
                    } else if (node instanceof TransformerNode tn) {
                        stored = tn.buffer().stored(); cap = tn.buffer().capacity();
                    } else if (node instanceof GeneratorNode gn) {
                        stored = gn.available(); cap = gn.capacity();
                    } else if (node instanceof ProcessingMachineNode pm) {
                        stored = pm.storedEnergy(); cap = pm.energyCapacity();
                    } else if (node instanceof MultiOutputMachineNode mm) {
                        stored = mm.storedEnergy(); cap = mm.energyCapacity();
                    } else if (node instanceof ReactorNode rn) {
                        stored = rn.stored(); cap = rn.bufferCapacity();
                    }
                    if (cap >= 0L) {
                        msg.append(Component.literal(" (" + stored + "/" + cap + " EU)"));
                    }
                    player.sendOverlayMessage(msg);
                }
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }
        if (kind == Kind.DYNAMITE_REMOTE && world.getBlockState(pos).getBlock() instanceof ExplosiveBlock1201) {
            if (player != null && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos)) {
                return InteractionResult.FAIL;
            }
            linkTarget(context.getItemInHand(), world, pos);
            if (player != null) player.sendOverlayMessage(Component.translatable("message.ic2port.remote_linked", pos.toShortString()));
            return InteractionResult.CONSUME;
        }
        return super.useOn(context);
    }

    public static int scanOres(Level world, BlockPos center, int radius) {
        return scanOreBreakdown(world, center, radius).values().stream().mapToInt(Integer::intValue).sum();
    }

    public static Map<Block, Integer> scanOreBreakdown(Level world, BlockPos center, int radius) {
        Map<Block, Integer> counts = new HashMap<>();
        int bottom = world.getMinY();
        int startY = Math.min(center.getY(), world.getMaxY());
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int y = startY; y >= bottom; y--) {
                    BlockPos p = new BlockPos(center.getX() + dx, y, center.getZ() + dz);
                    if (!world.hasChunkAt(p)) break;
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

    public static void linkTarget(ItemStack stack, Level world, BlockPos pos) {
        com.ic2port.fabric.v26.util.ItemNbt1206.update(stack, nbt -> {
            String dimId = world != null ? world.dimension().identifier().toString() : "";
            ListTag coords = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "coords", 10);
            for (int i = 0; i < coords.size(); i++) {
                CompoundTag c = com.ic2port.fabric.v26.util.Nbt121.listCompound(coords, i);
                if (com.ic2port.fabric.v26.util.Nbt121.getInt(c, "x") == pos.getX() && com.ic2port.fabric.v26.util.Nbt121.getInt(c, "y") == pos.getY() && com.ic2port.fabric.v26.util.Nbt121.getInt(c, "z") == pos.getZ()
                        && dimId.equals(com.ic2port.fabric.v26.util.Nbt121.getString(c, "dim"))) {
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
        });
    }

    public static int triggerRemote(Level world, ItemStack stack) {
        return triggerRemote(world, null, stack);
    }

    public static int triggerRemote(Level world, Player player, ItemStack stack) {
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
        if (nbt == null) return 0;
        String curDim = world.dimension().identifier().toString();
        int detonated = 0;
        if (com.ic2port.fabric.v26.util.Nbt121.containsType(nbt, "coords", 9)) {
            ListTag coords = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "coords", 10);
            ListTag remaining = new ListTag();
            for (int i = 0; i < coords.size(); i++) {
                CompoundTag entry = com.ic2port.fabric.v26.util.Nbt121.listCompound(coords, i);
                String entryDim = com.ic2port.fabric.v26.util.Nbt121.getString(entry, "dim");
                if (!entryDim.isEmpty() && !entryDim.equals(curDim)) {
                    remaining.add(entry);
                    continue;
                }
                BlockPos target = new BlockPos(com.ic2port.fabric.v26.util.Nbt121.getInt(entry, "x"), com.ic2port.fabric.v26.util.Nbt121.getInt(entry, "y"), com.ic2port.fabric.v26.util.Nbt121.getInt(entry, "z"));
                if (!world.hasChunkAt(target)) {
                    remaining.add(entry);
                    continue;
                }
                BlockState state = world.getBlockState(target);
                if (player != null && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                        world, player, target, state, world.getBlockEntity(target))) {
                    remaining.add(entry);
                    continue;
                }
                if (state.getBlock() instanceof ExplosiveBlock1201 exp && exp.prime(world, target, false, player)) {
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
            com.ic2port.fabric.v26.util.ItemNbt1206.set(stack, nbt);
            return detonated;
        }
        if (!com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "linked")) return 0;
        if (nbt.contains("linkDim") && !com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "linkDim").equals(curDim)) {
            return 0;
        }
        BlockPos target = new BlockPos(com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "linkX"), com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "linkY"), com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "linkZ"));
        if (!world.hasChunkAt(target)) return 0;
        BlockState state = world.getBlockState(target);
        if (player != null && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                world, player, target, state, world.getBlockEntity(target))) {
            return 0;
        }
        if (state.getBlock() instanceof ExplosiveBlock1201 exp && exp.prime(world, target, false, player)) {
            nbt.remove("linked");
            com.ic2port.fabric.v26.util.ItemNbt1206.set(stack, nbt);
            return 1;
        }
        return 0;
    }

    public static SimpleContainer loadToolbox(ItemStack stack, Player user) {
        SimpleContainer inv = new SimpleContainer(9) {
            @Override public void setChanged() {
                super.setChanged();
                boolean any = false;
                ListTag list = new ListTag();
                for (int i = 0; i < getContainerSize(); i++) {
                    ItemStack st = getItem(i);
                    if (!st.isEmpty()) any = true;
                    list.add(st.isEmpty() ? new CompoundTag() : com.ic2port.fabric.v26.util.ItemNbt1206.encodeItem(st));
                }
                if (any) {
                    com.ic2port.fabric.v26.util.ItemNbt1206.put(stack, "toolbox", list);
                } else {
                    com.ic2port.fabric.v26.util.ItemNbt1206.remove(stack, "toolbox");
                }
            }
        };
        ListTag list = com.ic2port.fabric.v26.util.ItemNbt1206.getList(stack, "toolbox", 10);
        for (int i = 0; i < Math.min(9, list.size()); i++) {
            if (!com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i).isEmpty()) inv.setItem(i, com.ic2port.fabric.v26.util.ItemNbt1206.decodeItem(com.ic2port.fabric.v26.util.Nbt121.listCompound(list, i)));
        }
        return inv;
    }

    @Override public boolean isBarVisible(ItemStack stack) {
        return capacity() > 0;
    }
}
