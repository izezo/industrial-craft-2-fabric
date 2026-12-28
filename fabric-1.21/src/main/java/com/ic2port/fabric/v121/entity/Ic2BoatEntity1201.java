package com.ic2port.fabric.v121.entity;

import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.FluidTags;
//? if <1.21.11 {
import net.minecraft.world.GameRules;
//? }
import net.minecraft.world.World;
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import com.ic2port.fabric.v121.item.TreetapItem1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import net.minecraft.util.math.Vec3d;

/** IC2 Boat entity supporting rubber (fragile), carbon (durable/fast), and electric (lava-proof/EU-powered) variants. */
public final class Ic2BoatEntity1201 extends BoatEntity {
    public static final String KIND_RUBBER = "rubber";
    public static final String KIND_CARBON = "carbon";
    public static final String KIND_ELECTRIC = "electric";

    private static final TrackedData<String> BOAT_KIND = DataTracker.registerData(
            Ic2BoatEntity1201.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Boolean> POWERED = DataTracker.registerData(
            Ic2BoatEntity1201.class, TrackedDataHandlerRegistry.BOOLEAN);
    private double prevServerX;
    private double prevServerZ;
    private double lastStepSpeed;
    private boolean hasPrevServerPos;
    private int poweredGraceTicks;

    public Ic2BoatEntity1201(EntityType<? extends BoatEntity> entityType, World world) {
        //? if <1.21.2 {
        super(entityType, world);
        //? } else {
        /*super(entityType, world, () -> ModItems1201.byId("rubber_boat"));*/
        //? }
    }

    @Override
    protected void initDataTracker(net.minecraft.entity.data.DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(BOAT_KIND, KIND_RUBBER);
        builder.add(POWERED, false);
    }

    public String boatKind() {
        String k = dataTracker.get(BOAT_KIND);
        if (KIND_CARBON.equals(k) || KIND_ELECTRIC.equals(k)) return k;
        return KIND_RUBBER;
    }

    public void setBoatKind(String kind) {
        if (KIND_CARBON.equals(kind) || KIND_ELECTRIC.equals(kind)) {
            dataTracker.set(BOAT_KIND, kind);
        } else {
            dataTracker.set(BOAT_KIND, KIND_RUBBER);
        }
    }

    public boolean canFloatOnLava() {
        return KIND_ELECTRIC.equals(boatKind());
    }

    @Override
    public boolean isFireImmune() {
        return canFloatOnLava() || super.isFireImmune();
    }

    //? if <1.21.2 {
    @Override
    public Item asItem() {
        Item item = ModItems1201.byId(boatKind() + "_boat");
        return item != null ? item : super.asItem();
    }
    //? } else {
    /*public Item boatItem() {
        Item item = ModItems1201.byId(boatKind() + "_boat");
        return item != null ? item : super.asItem();
    }*/
    //? }

    @Override
    protected void fall(double heightDifference, boolean onGround, net.minecraft.block.BlockState state, net.minecraft.util.math.BlockPos landedPosition) {
        if (isTouchingWater() || isInLava()) {
            fallDistance = 0.0f;
            if (onGround) onLanding();
            return;
        }
        if (!onGround && heightDifference < 0.0) {
            fallDistance = (float) (fallDistance - heightDifference);
        }
        //? if <1.21.2 {
        if (onGround && fallDistance > 3.0f && !com.ic2port.fabric.v121.util.World121.entityWorld(this).isClient && !isRemoved()) {
            if (com.ic2port.fabric.v121.util.World121.entityWorld(this) instanceof net.minecraft.server.world.ServerWorld _sw && com.ic2port.fabric.v121.util.World121.doEntityDrops(_sw)) {
                String kind = boatKind();
                if (KIND_RUBBER.equals(kind)) {
                    Item broken = ModItems1201.byId("broken_rubber_boat");
                    if (broken != null) dropItem(broken);
                } else {
                    dropItem(asItem());
                }
            }
            discard();
        }
        //? } else {
        /*if (onGround && fallDistance > 3.0f && com.ic2port.fabric.v121.util.World121.entityWorld(this) instanceof net.minecraft.server.world.ServerWorld swd && !isRemoved()) {
            if (com.ic2port.fabric.v121.util.World121.doEntityDrops(swd)) {
                String kind = boatKind();
                if (KIND_RUBBER.equals(kind)) {
                    Item broken = ModItems1201.byId("broken_rubber_boat");
                    if (broken != null) dropItem(swd, broken);
                } else {
                    dropItem(swd, boatItem());
                }
            }
            discard();
        }*/
        //? }
        if (onGround) onLanding();
    }

    @Override
    public void tick() {
        double preVelSq = getVelocity().horizontalLengthSquared();
        super.tick();
        World world = com.ic2port.fabric.v121.util.World121.entityWorld(this);
        String kind = boatKind();
        double stepSpeed = hasPrevServerPos ? Math.hypot(getX() - prevServerX, getZ() - prevServerZ) : 0.0;
        if (!world.isClient && KIND_RUBBER.equals(kind) && horizontalCollision
                && ((lastStepSpeed > 0.35 && stepSpeed < 0.08) || preVelSq > 0.14)) {
            if (world instanceof net.minecraft.server.world.ServerWorld swd && com.ic2port.fabric.v121.util.World121.doEntityDrops(swd)) {
                Item broken = ModItems1201.byId("broken_rubber_boat");
                //? if <1.21.2 {
                if (broken != null) dropItem(broken);
                //? } else {
                /*if (broken != null) dropItem(swd, broken);*/
                //? }
            }
            discard();
            return;
        }
        if (KIND_ELECTRIC.equals(kind)) {
            if (isOnFire()) extinguish();
            if (isInLava()) fallDistance = 0.0f;
            if (isInLava() && !isSubmergedIn(FluidTags.LAVA) && !isSubmergedInWater()) {
                for (Entity passenger : getPassengerList()) {
                    if (passenger.isOnFire()) passenger.extinguish();
                }
            }
        }
        if (hasPassengers() && getControllingPassenger() instanceof PlayerEntity rider) {
            if (KIND_CARBON.equals(kind)) {
                if (isTouchingWater()) {
                    var v = getVelocity().multiply(1.03, 1.0, 1.03);
                    double maxSq = 0.35 * 0.35;
                    double hSq = v.x * v.x + v.z * v.z;
                    if (hSq > maxSq) {
                        double scale = Math.sqrt(maxSq / hSq);
                        v = new Vec3d(v.x * scale, v.y, v.z * scale);
                    }
                    setVelocity(v);
                }
            } else if (KIND_ELECTRIC.equals(kind)) {
                boolean onLiquid = isTouchingWater() || isInLava();
                boolean riderInput = isPaddleMoving(0) || isPaddleMoving(1)
                        || Math.abs(rider.forwardSpeed) > 0.01f
                        || Math.abs(rider.sidewaysSpeed) > 0.01f;
                boolean moving = riderInput && (onLiquid || getVelocity().horizontalLengthSquared() > 0.00001);
                boolean powered;
                if (world.isClient) {
                    powered = dataTracker.get(POWERED);
                } else {
                    if (onLiquid && riderInput) {
                        if (drainPlayerEu(rider, 4)) {
                            poweredGraceTicks = 4;
                            powered = true;
                        } else {
                            poweredGraceTicks = 0;
                            powered = false;
                        }
                    } else if (onLiquid && poweredGraceTicks > 0) {
                        poweredGraceTicks--;
                        powered = poweredGraceTicks > 0;
                    } else {
                        powered = false;
                    }
                    dataTracker.set(POWERED, powered);
                }
                if (onLiquid) {
                    if (powered) {
                        var v = getVelocity().multiply(1.06, 1.0, 1.06);
                        double maxSq = 0.68 * 0.68;
                        double hSq = v.x * v.x + v.z * v.z;
                        if (hSq > maxSq) {
                            double scale = Math.sqrt(maxSq / hSq);
                            v = new Vec3d(v.x * scale, v.y, v.z * scale);
                        }
                        setVelocity(v);
                    } else if (moving) {
                        // Unpowered electric boat moves slowly (cap speed instead of collapsing to 0 each tick)
                        var v = getVelocity();
                        double maxUnpoweredSq = 0.12 * 0.12;
                        double hSq = v.x * v.x + v.z * v.z;
                        if (hSq > maxUnpoweredSq) {
                            double scale = Math.sqrt(maxUnpoweredSq / hSq);
                            setVelocity(v.x * scale, v.y, v.z * scale);
                        }
                    }
                } else {
                    var v = getVelocity();
                    double maxLandSq = 0.45 * 0.45;
                    double hSq = v.x * v.x + v.z * v.z;
                    if (hSq > maxLandSq) {
                        double scale = Math.sqrt(maxLandSq / hSq);
                        setVelocity(v.x * scale, v.y, v.z * scale);
                    }
                }
            }
        } else if (!world.isClient) {
            poweredGraceTicks = 0;
            if (dataTracker.get(POWERED)) {
                dataTracker.set(POWERED, false);
            }
        }
        if (!world.isClient) {
            prevServerX = getX();
            prevServerZ = getZ();
            lastStepSpeed = stepSpeed;
            hasPrevServerPos = true;
        }
    }

    private static boolean drainPlayerEu(PlayerEntity player, long amount) {
        // Prefer worn energy packs (BatPack / AdvBatPack / EnergyPack / Lappack)
        for (net.minecraft.entity.EquipmentSlot eq : new net.minecraft.entity.EquipmentSlot[]{
                net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET}) {
            ItemStack armor = player.getEquippedStack(eq);
            if (armor.getItem() instanceof ElectricArmorItem1201 e
                    && e.spec().hasEffect(ArmorCatalog.Effect.PACK_CHARGE)
                    && ChargeableItem1201.charge(armor) >= amount
                    && ChargeableItem1201.extract(armor, amount) >= amount) {
                return true;
            }
        }
        // Fallback to carried batteries/crystals (never drain tools/weapons/armors)
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!(st.getItem() instanceof ChargeableItem1201)) continue;
            if (st.getItem() instanceof TreetapItem1201) continue;
            if (st.getItem() instanceof UtilityToolItem1201 u
                    && u.kind() != UtilityToolItem1201.Kind.TOOLBOX) continue;
            if (ChargeableItem1201.charge(st) >= amount
                    && ChargeableItem1201.extract(st, amount) >= amount) return true;
        }
        return false;
    }

    //? if <1.21.6 {
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        writeIc2EntityNbt(nbt);
    }
    //? } else {
    /*@Override protected void writeCustomData(net.minecraft.storage.WriteView view) {
        super.writeCustomData(view);
        NbtCompound _ic2Nbt = new NbtCompound();
        writeIc2EntityNbt(_ic2Nbt);
        com.ic2port.fabric.v121.util.View121.putAll(view, _ic2Nbt);
    }*/
    //? }
    private void writeIc2EntityNbt(NbtCompound nbt) {nbt.putString("Ic2BoatKind", boatKind());
    }

    //? if <1.21.6 {
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        readIc2EntityNbt(nbt);
    }
    //? } else {
    /*@Override protected void readCustomData(net.minecraft.storage.ReadView view) {
        super.readCustomData(view);
        readIc2EntityNbt(com.ic2port.fabric.v121.util.View121.toNbt(view));
    }*/
    //? }
    private void readIc2EntityNbt(NbtCompound nbt) {if (nbt.contains("Ic2BoatKind")) setBoatKind(com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "Ic2BoatKind"));
    }
}
