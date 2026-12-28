package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v26.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import com.ic2port.core.energy.SteamBoilerState;
import com.ic2port.fabric.v26.reactor.ReactorChamberBlock1201;
import com.ic2port.fabric.v26.reactor.ReactorChamberBlockEntity1201;
import com.ic2port.fabric.v26.reactor.ReactorPortBlock1201;
import com.ic2port.fabric.v26.reactor.ReactorPortBlockEntity1201;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Diagnostic meters:
 * - {@code WIND_METER}: electric (10k EU, LV, 50 EU/use) measuring local wind & inspecting Wind Generators.
 * - {@code THERMOMETER}: inspects heat/temperature/coolant on reactors, boilers, and machines.
 */
public final class DiagnosticMeterItem1201 extends Item {
    public enum Kind { WIND_METER, THERMOMETER }

    public static final long WIND_METER_CAPACITY = 10_000L;
    public static final long WIND_METER_EU_USE = 50L;

    private final Kind kind;

    public DiagnosticMeterItem1201(Kind kind, Properties settings) {
        super(settings.stacksTo(1));
        this.kind = kind;
    }

    public Kind kind() { return kind; }

    public static double measureWindStrength(Level world, BlockPos pos) {
        return measureWindStrength(world, pos, 0);
    }

    public static double measureWindStrength(Level world, BlockPos pos, int obstructedBlocks) {
        if (world == null || pos == null || !world.dimensionType().hasSkyLight() || pos.getY() <= 64) return 0.0;
        double base = 14.0 + Math.min(66.0, Math.max(0.0, pos.getY() - 60) * 0.6);
        double weather = world.isThundering() ? 1.5 : (world.isRaining() ? 1.25 : 1.0);
        double skyFactor = world.canSeeSky(pos.above()) ? 1.0 : 0.25;
        double clearFactor = Math.max(0.0, 1.0 - Math.min(obstructedBlocks, 25) * 0.04);
        return Math.round(base * weather * skyFactor * clearFactor * 10.0) / 10.0;
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (kind != Kind.WIND_METER) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        if (!world.isClientSide()) {
            if (ChargeableItem1201.charge(stack) < WIND_METER_EU_USE) {
                user.sendOverlayMessage(Component.translatable("message.ic2port.wind_meter_needs_eu", WIND_METER_EU_USE));
                return com.ic2port.fabric.v26.util.Res121.fail(stack);
            }
            ChargeableItem1201.extract(stack, WIND_METER_EU_USE);
            double wind = measureWindStrength(world, user.blockPosition());
            user.sendOverlayMessage(Component.translatable("message.ic2port.wind_meter",
                    String.format(Locale.ROOT, "%.1f", wind)));
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        BlockEntity be = world.getBlockEntity(pos);
        if (world.isClientSide() || player == null) {
            if (kind == Kind.WIND_METER) {
                boolean isWindGen = be instanceof GeneratorBlockEntity1201 gen
                        && ("wind_generator".equals(gen.spec().id()) || "wind_kinetic_generator".equals(gen.spec().id()));
                return isWindGen ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            boolean thermometerTarget = be instanceof ReactorBlockEntity1201
                    || (be instanceof ReactorChamberBlockEntity1201 && ReactorChamberBlock1201.findAdjacentReactor(world, pos) != null)
                    || (be instanceof ReactorPortBlockEntity1201 && ReactorPortBlock1201.findCoreReactor(world, pos) != null)
                    || be instanceof GeneratorBlockEntity1201
                    || be instanceof ProcessingMachineBlockEntity1201
                    || be instanceof MultiOutputMachineBlockEntity1201;
            return thermometerTarget ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        if (kind == Kind.WIND_METER) {
            if (!(be instanceof GeneratorBlockEntity1201 gen)
                    || (!"wind_generator".equals(gen.spec().id()) && !"wind_kinetic_generator".equals(gen.spec().id()))) {
                return InteractionResult.PASS;
            }
            ItemStack stack = context.getItemInHand();
            if (ChargeableItem1201.charge(stack) < WIND_METER_EU_USE) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.wind_meter_needs_eu", WIND_METER_EU_USE));
                return InteractionResult.FAIL;
            }
            ChargeableItem1201.extract(stack, WIND_METER_EU_USE);
            double wind;
            int obstructed;
            if ("wind_kinetic_generator".equals(gen.spec().id())) {
                GeneratorBlockEntity1201.WindReading reading =
                        GeneratorBlockEntity1201.measureKineticWind(world, pos, gen.facing());
                wind = Math.round(reading.wind() * 10.0) / 10.0;
                obstructed = reading.frontBlocked() ? 9 : reading.frontSolid();
            } else {
                obstructed = 0;
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dy = 0; dy <= 5; dy++) {
                        for (int dz = -4; dz <= 4; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            BlockPos check = pos.offset(dx, dy, dz);
                            if (world.hasChunkAt(check) && world.getBlockState(check).isSolidRender()) {
                                obstructed++;
                            }
                        }
                    }
                }
                wind = measureWindStrength(world, pos, obstructed);
            }
            boolean hasRotor = gen.hasInstalledRotor() || "wind_generator".equals(gen.spec().id());
            player.sendOverlayMessage(Component.translatable("message.ic2port.wind_meter_gen",
                    String.format(Locale.ROOT, "%.1f", wind),
                    Component.translatable(hasRotor ? "message.ic2port.on" : "message.ic2port.off"),
                    obstructed));
            return InteractionResult.CONSUME;
        }
        ReactorBlockEntity1201 reactor = null;
        if (be instanceof ReactorBlockEntity1201 r) {
            reactor = r;
        } else if (be instanceof ReactorChamberBlockEntity1201) {
            reactor = ReactorChamberBlock1201.findAdjacentReactor(world, pos);
        } else if (be instanceof ReactorPortBlockEntity1201) {
            reactor = ReactorPortBlock1201.findCoreReactor(world, pos);
        }
        if (reactor != null) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.thermometer_reactor",
                    reactor.state().heat(), reactor.state().maxHeat(),
                    Component.translatable(reactor.isFluidReactor()
                            ? "screen.ic2port.reactor_fluid_mode" : "screen.ic2port.reactor_eu_mode")));
            return InteractionResult.CONSUME;
        }
        if (be instanceof GeneratorBlockEntity1201 gen) {
            if ("steam_generator".equals(gen.spec().id())) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.thermometer_boiler",
                        gen.properties().get(5), gen.boiler().calcification() * 100 / SteamBoilerState.MAX_CALCIFICATION));
            } else {
                player.sendOverlayMessage(Component.translatable("message.ic2port.thermometer_machine", gen.heatNode().buffer()));
            }
            return InteractionResult.CONSUME;
        }
        if (be instanceof ProcessingMachineBlockEntity1201 machine) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.thermometer_machine",
                    machine.properties().get(4)));
            return InteractionResult.CONSUME;
        }
        if (be instanceof MultiOutputMachineBlockEntity1201 multi) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.thermometer_machine",
                    multi.heat()));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) { return true; }
    @Override public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) { return false; }

    @Override public boolean isBarVisible(ItemStack stack) { return kind == Kind.WIND_METER; }
    @Override public int getBarWidth(ItemStack stack) {
        return kind == Kind.WIND_METER
                ? (int) Math.min(13L, ChargeableItem1201.charge(stack) * 13L / WIND_METER_CAPACITY) : 0;
    }
    @Override public int getBarColor(ItemStack stack) { return 0x4AA3FF; }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        if (kind == Kind.WIND_METER) {
            tooltip.add(Component.translatable("tooltip.ic2port.charge",
                    ChargeableItem1201.charge(stack), WIND_METER_CAPACITY));
            tooltip.add(Component.translatable("tooltip.ic2port.tier", "LV"));
        }
    }
}
