package com.ic2port.fabric.v114.item;

import com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import com.ic2port.core.energy.SteamBoilerState;
import com.ic2port.fabric.v114.reactor.ReactorChamberBlock1201;
import com.ic2port.fabric.v114.reactor.ReactorChamberBlockEntity1201;
import com.ic2port.fabric.v114.reactor.ReactorPortBlock1201;
import com.ic2port.fabric.v114.reactor.ReactorPortBlockEntity1201;
import java.util.Locale;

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

    public DiagnosticMeterItem1201(Kind kind, Settings settings) {
        super(settings.maxCount(1).maxDamage(-1));
        this.kind = kind;
    }

    public Kind kind() { return kind; }

    public static double measureWindStrength(World world, BlockPos pos) {
        return measureWindStrength(world, pos, 0);
    }

    public static double measureWindStrength(World world, BlockPos pos, int obstructedBlocks) {
        if (world == null || pos == null || !world.getDimension().hasSkyLight() || pos.getY() <= 64) return 0.0;
        double base = 14.0 + Math.min(66.0, Math.max(0.0, pos.getY() - 60) * 0.6);
        double weather = world.isThundering() ? 1.5 : (world.isRaining() ? 1.25 : 1.0);
        double skyFactor = world.isSkyVisible(pos.up()) ? 1.0 : 0.25;
        double clearFactor = Math.max(0.0, 1.0 - Math.min(obstructedBlocks, 25) * 0.04);
        return Math.round(base * weather * skyFactor * clearFactor * 10.0) / 10.0;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (kind != Kind.WIND_METER) return new TypedActionResult<>(net.minecraft.util.ActionResult.PASS, stack);
        if (!world.isClient) {
            if (ChargeableItem1201.charge(stack) < WIND_METER_EU_USE) {
                user.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.wind_meter_needs_eu", WIND_METER_EU_USE), true);
                return new TypedActionResult<>(net.minecraft.util.ActionResult.FAIL, stack);
            }
            ChargeableItem1201.extract(stack, WIND_METER_EU_USE);
            double wind = measureWindStrength(world, user.getBlockPos());
            user.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.wind_meter",
                    String.format(Locale.ROOT, "%.1f", wind)), true);
        }
        return new TypedActionResult<>(net.minecraft.util.ActionResult.SUCCESS, stack);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        BlockPos pos = context.getBlockPos();
        BlockEntity be = world.getBlockEntity(pos);
        if (world.isClient || player == null) {
            if (kind == Kind.WIND_METER) {
                boolean isWindGen = be instanceof GeneratorBlockEntity1201
                        && ("wind_generator".equals(((GeneratorBlockEntity1201) be).generatorId())
                        || "wind_kinetic_generator".equals(((GeneratorBlockEntity1201) be).generatorId()));
                return isWindGen ? ActionResult.SUCCESS : ActionResult.PASS;
            }
            boolean thermometerTarget = be instanceof ReactorBlockEntity1201
                    || (be instanceof ReactorChamberBlockEntity1201 && ReactorChamberBlock1201.findAdjacentReactor(world, pos) != null)
                    || (be instanceof ReactorPortBlockEntity1201 && ReactorPortBlock1201.findCoreReactor(world, pos) != null)
                    || be instanceof GeneratorBlockEntity1201
                    || be instanceof ProcessingMachineBlockEntity1201
                    || be instanceof MultiOutputMachineBlockEntity1201;
            return thermometerTarget ? ActionResult.SUCCESS : ActionResult.PASS;
        }

        if (kind == Kind.WIND_METER) {
            if (!(be instanceof GeneratorBlockEntity1201)
                    || (!"wind_generator".equals(((GeneratorBlockEntity1201) (be)).spec().id()) && !"wind_kinetic_generator".equals(((GeneratorBlockEntity1201) (be)).spec().id()))) {
                return ActionResult.PASS;
            } GeneratorBlockEntity1201 gen = (GeneratorBlockEntity1201) (be); 
            ItemStack stack = context.getStack();
            if (ChargeableItem1201.charge(stack) < WIND_METER_EU_USE) {
                player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.wind_meter_needs_eu", WIND_METER_EU_USE), true);
                return ActionResult.FAIL;
            }
            ChargeableItem1201.extract(stack, WIND_METER_EU_USE);
            double wind;
            int obstructed;
            if ("wind_kinetic_generator".equals(gen.generatorId())) {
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
                            BlockPos check = pos.add(dx, dy, dz);
                            if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, check) && world.getBlockState(check).isFullOpaque(world, check)) {
                                obstructed++;
                            }
                        }
                    }
                }
                wind = measureWindStrength(world, pos, obstructed);
            }
            boolean hasRotor = gen.hasInstalledRotor() || "wind_generator".equals(gen.generatorId());
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.wind_meter_gen",
                    String.format(Locale.ROOT, "%.1f", wind),
                    com.ic2port.fabric.v114.util.Text119.translatable(hasRotor ? "message.ic2port.on" : "message.ic2port.off"),
                    obstructed), true);
            return ActionResult.SUCCESS;
        }
        ReactorBlockEntity1201 reactor = null;
        if (be instanceof ReactorBlockEntity1201) { ReactorBlockEntity1201 r = (ReactorBlockEntity1201) (be); 
            reactor = r;
        } else if (be instanceof ReactorChamberBlockEntity1201) {
            reactor = ReactorChamberBlock1201.findAdjacentReactor(world, pos);
        } else if (be instanceof ReactorPortBlockEntity1201) {
            reactor = ReactorPortBlock1201.findCoreReactor(world, pos);
        }
        if (reactor != null) {
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.thermometer_reactor",
                    reactor.state().heat(), reactor.state().maxHeat(),
                    com.ic2port.fabric.v114.util.Text119.translatable(reactor.isFluidReactor()
                            ? "screen.ic2port.reactor_fluid_mode" : "screen.ic2port.reactor_eu_mode")), true);
            return ActionResult.SUCCESS;
        }
        if (be instanceof GeneratorBlockEntity1201) { GeneratorBlockEntity1201 gen = (GeneratorBlockEntity1201) (be); 
            if ("steam_generator".equals(gen.generatorId())) {
                player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.thermometer_boiler",
                        gen.properties().get(5), gen.boiler().calcification() * 100 / SteamBoilerState.MAX_CALCIFICATION), true);
            } else {
                player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.thermometer_machine", gen.heatNode().buffer()), true);
            }
            return ActionResult.SUCCESS;
        }
        if (be instanceof ProcessingMachineBlockEntity1201) { ProcessingMachineBlockEntity1201 machine = (ProcessingMachineBlockEntity1201) (be); 
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.thermometer_machine",
                    machine.properties().get(4)), true);
            return ActionResult.SUCCESS;
        }
        if (be instanceof MultiOutputMachineBlockEntity1201) { MultiOutputMachineBlockEntity1201 multi = (MultiOutputMachineBlockEntity1201) (be); 
            player.addChatMessage(com.ic2port.fabric.v114.util.Text119.translatable("message.ic2port.thermometer_machine",
                    multi.heat()), true);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) { return true; }
    public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) { return false; }

    public boolean isItemBarVisible(ItemStack stack) { return kind == Kind.WIND_METER; }
    public int getItemBarStep(ItemStack stack) {
        return kind == Kind.WIND_METER
                ? (int) Math.min(13L, ChargeableItem1201.charge(stack) * 13L / WIND_METER_CAPACITY) : 0;
    }
    public int getItemBarColor(ItemStack stack) { return 0x4AA3FF; }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        if (kind == Kind.WIND_METER) {
            tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.charge",
                    ChargeableItem1201.charge(stack), WIND_METER_CAPACITY));
            tooltip.add(com.ic2port.fabric.v114.util.Text119.translatable("tooltip.ic2port.tier", "LV"));
        }
    }
}
