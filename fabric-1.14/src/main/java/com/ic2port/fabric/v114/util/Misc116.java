package com.ic2port.fabric.v114.util;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Small MC 1.15.2 compatibility helpers for ItemStack / Block / Entity / Dimension deltas. */
public final class Misc116 {
    private Misc116() { }

    public static Vec3d ofCenter(BlockPos pos) {
        return new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    public static Vec3d ofBottomCenter(BlockPos pos) {
        return new Vec3d(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
    }

    public static boolean canCombine(ItemStack a, ItemStack b) {
        if (a == null || b == null) return false;
        if (a.isEmpty() && b.isEmpty()) return true;
        return a.getItem() == b.getItem() && ItemStack.areTagsEqual(a, b);
    }

    public static boolean isOf(ItemStack stack, net.minecraft.item.Item item) {
        return stack != null && stack.getItem() == item;
    }

    public static boolean isIn(ItemStack stack, net.minecraft.tag.Tag<net.minecraft.item.Item> tag) {
        return stack != null && tag != null && tag.contains(stack.getItem());
    }

    public static boolean isIn(net.minecraft.block.BlockState state, net.minecraft.tag.Tag<net.minecraft.block.Block> tag) {
        return state != null && tag != null && state.matches(tag);
    }

    public static void offerOrDrop(net.minecraft.entity.player.PlayerInventory inv, net.minecraft.item.ItemStack stack) {
        if (inv == null || inv.player == null || stack == null || stack.isEmpty()) return;
        if (inv.player instanceof net.minecraft.server.network.ServerPlayerEntity) {
            inv.offerOrDrop(inv.player.world, stack);
        } else if (!inv.insertStack(stack) && !inv.player.world.isClient) {
            inv.player.dropItem(stack, false);
        }
    }

    public static void setPos(net.minecraft.entity.Entity entity, net.minecraft.util.math.Vec3d v) {
        if (entity != null && v != null) entity.updatePosition(v.x, v.y, v.z);
    }

    public static void readBe(net.minecraft.block.entity.BlockEntity be, net.minecraft.nbt.CompoundTag nbt) {
        if (be == null || nbt == null) return;
        be.fromTag(nbt);
    }

    public static void setBlockEntityNbt(ItemStack stack, net.minecraft.block.entity.BlockEntityType<?> type, net.minecraft.nbt.CompoundTag nbt) {
        if (stack == null) return;
        if (nbt == null || nbt.isEmpty()) {
            stack.removeSubTag("BlockEntityTag");
            return;
        }
        stack.getOrCreateSubTag("BlockEntityTag").copyFrom(nbt);
    }

    public static net.minecraft.util.math.BlockPos withY(net.minecraft.util.math.BlockPos pos, int y) {
        return new net.minecraft.util.math.BlockPos(pos.getX(), y, pos.getZ());
    }

    public static boolean isOf(net.minecraft.block.BlockState state, net.minecraft.block.Block block) {
        return state != null && state.getBlock() == block;
    }

    public static boolean isOf(net.minecraft.fluid.FluidState state, net.minecraft.fluid.Fluid fluid) {
        return state != null && state.getFluid() == fluid;
    }

    public static boolean isOf(com.ic2port.fabric.v114.fluid.compat.FluidVariant v, net.minecraft.fluid.Fluid fluid) {
        return v != null && v.isOf(fluid);
    }

    public static boolean isOf(com.ic2port.fabric.v114.fluid.compat.ItemVariant v, net.minecraft.item.Item item) {
        return v != null && v.getItem() == item;
    }

    public static boolean isIn(net.minecraft.world.biome.Biome biome, String categoryName) {
        return biome != null && biome.getCategory().name().equals(categoryName);
    }

    public static boolean canBeNested(net.minecraft.item.Item item) {
        if (item == null) return false;
        net.minecraft.util.Identifier id = Reg119.ITEM.getId(item);
        if ("ic2port".equals(id.getNamespace())
                && ("personal_safe".equals(id.getPath()) || "personal_chest".equals(id.getPath()))) {
            return false;
        }
        if (item instanceof net.minecraft.item.BlockItem) {
            net.minecraft.block.Block b = ((net.minecraft.item.BlockItem) item).getBlock();
            if (b instanceof net.minecraft.block.ShulkerBoxBlock) return false;
        }
        return true;
    }

    public static net.minecraft.block.entity.BlockEntity createBe(net.minecraft.block.BlockEntityProvider provider,
            net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState state, net.minecraft.world.World world) {
        if (provider == null) return null;
        if (state != null && state.getBlock() instanceof com.ic2port.fabric.v114.energy.StorageBlock1201) {
            return new com.ic2port.fabric.v114.energy.StorageBlockEntity1201(state);
        }
        return provider.createBlockEntity(world);
    }

    public static boolean hasRecipeRemainder(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.getItem() instanceof com.ic2port.fabric.v114.item.CraftingToolItem1201
                        || stack.getItem().hasRecipeRemainder());
    }

    public static ItemStack getRecipeRemainder(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;
        if (stack.getItem() instanceof com.ic2port.fabric.v114.item.CraftingToolItem1201) {
            return ((com.ic2port.fabric.v114.item.CraftingToolItem1201) stack.getItem()).getRecipeRemainder(stack);
        }
        if (stack.getItem().getRecipeRemainder() == null) return ItemStack.EMPTY;
        return new ItemStack(stack.getItem().getRecipeRemainder());
    }

    public static void applyCraftingToolRemainders(net.minecraft.inventory.Inventory inv,
            net.minecraft.util.DefaultedList<ItemStack> rem) {
        if (inv == null || rem == null) return;
        int n = Math.min(inv.getInvSize(), rem.size());
        for (int i = 0; i < n; i++) {
            ItemStack st = inv.getInvStack(i);
            if (!st.isEmpty() && rem.get(i).isEmpty()
                    && st.getItem() instanceof com.ic2port.fabric.v114.item.CraftingToolItem1201) {
                rem.set(i, ((com.ic2port.fabric.v114.item.CraftingToolItem1201) st.getItem()).getRecipeRemainder(st));
            }
        }
    }

    public static boolean is117RawMetal(String id) {
        if (id == null) return false;
        String path = id;
        int colon = path.indexOf(':');
        if (colon >= 0) path = path.substring(colon + 1);
        return path.equals("raw_tin") || path.equals("raw_lead") || path.equals("raw_silver")
                || path.equals("raw_uranium") || path.equals("raw_copper") || path.equals("raw_iron")
                || path.equals("raw_gold")
                || path.startsWith("raw_tin_") || path.startsWith("raw_lead_")
                || path.startsWith("raw_silver_") || path.startsWith("raw_uranium_")
                || path.startsWith("raw_copper_") || path.startsWith("raw_iron_")
                || path.startsWith("raw_gold_");
    }

    public static String toCoreItemId(String id) {
        if (id == null) return null;
        if ("ic2port:copper_ingot".equals(id)) return "minecraft:copper_ingot";
        if ("ic2port:copper_ore".equals(id)) return "minecraft:copper_ore";
        if ("ic2port:copper_block".equals(id)) return "minecraft:copper_block";
        return id;
    }

    public static int getItemBarStep(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isDamageable()) return 0;
        int max = stack.getMaxDamage();
        if (max <= 0) return 0;
        return Math.round(13.0f - (float) stack.getDamage() * 13.0f / (float) max);
    }

    public static net.minecraft.nbt.CompoundTag writeEntityNbt(net.minecraft.entity.Entity e, net.minecraft.nbt.CompoundTag nbt) {
        return e.toTag(nbt);
    }

    public static void readEntityNbt(net.minecraft.entity.Entity e, net.minecraft.nbt.CompoundTag nbt) {
        e.fromTag(nbt);
    }

    public static String remap116ItemId(String id) {
        if (id == null) return null;
        if ("minecraft:copper_ingot".equals(id)) return "ic2port:copper_ingot";
        if ("minecraft:copper_ore".equals(id)) return "ic2port:copper_ore";
        if ("minecraft:copper_block".equals(id)) return "ic2port:copper_block";
        return id;
    }

    /** @deprecated Unused compatibility stub kept for parity across trees. */
    @Deprecated
    public static boolean canModifyAt(net.minecraft.entity.player.PlayerEntity p, net.minecraft.world.World w, net.minecraft.util.math.BlockPos pos) {
        return p != null && w != null && p.canModifyWorld() && w.canPlayerModifyAt(p, pos);
    }

    public static boolean isToolItem(net.minecraft.block.BlockState state) {
        return state != null && !state.getMaterial().canBreakByHand();
    }

    public static boolean needsDiamondTool(net.minecraft.block.BlockState state) {
        return state != null
                && !new ItemStack(net.minecraft.item.Items.IRON_PICKAXE).isEffectiveOn(state)
                && new ItemStack(net.minecraft.item.Items.DIAMOND_PICKAXE).isEffectiveOn(state);
    }

    public static boolean isAxeEffective116(net.minecraft.block.BlockState state) {
        return state != null && new ItemStack(net.minecraft.item.Items.DIAMOND_AXE).getMiningSpeed(state) > 1.0f;
    }

    public static boolean isHoeEffective116(net.minecraft.block.BlockState state) {
        if (state == null) return false;
        net.minecraft.block.Block b = state.getBlock();
        return b == net.minecraft.block.Blocks.HAY_BLOCK
                || b == net.minecraft.block.Blocks.SPONGE
                || b == net.minecraft.block.Blocks.WET_SPONGE
                || b == net.minecraft.block.Blocks.DRIED_KELP_BLOCK
                || state.matches(net.minecraft.tag.BlockTags.LEAVES)
                || new ItemStack(net.minecraft.item.Items.DIAMOND_HOE).getMiningSpeed(state) > 1.0f;
    }

    public static boolean isDirt116(net.minecraft.block.BlockState state) {
        if (state == null) return false;
        net.minecraft.block.Block b = state.getBlock();
        return b == net.minecraft.block.Blocks.DIRT
                || b == net.minecraft.block.Blocks.GRASS_BLOCK
                || b == net.minecraft.block.Blocks.COARSE_DIRT
                || b == net.minecraft.block.Blocks.PODZOL
                || b == net.minecraft.block.Blocks.MYCELIUM;
    }

    public static net.minecraft.text.Text nameOf(net.minecraft.block.Block block) {
        return block == null ? Text119.literal("") : Text119.translatable(block.getTranslationKey());
    }

    public static net.minecraft.text.Text nameOf(net.minecraft.item.Item item) {
        return item == null ? Text119.literal("") : Text119.translatable(item.getTranslationKey());
    }

    public static String shortPos(net.minecraft.util.math.Vec3i p) {
        return p == null ? "-" : (p.getX() + ", " + p.getY() + ", " + p.getZ());
    }

    private static final java.util.Map<Class<?>, java.util.Optional<java.lang.reflect.Method>> SLOT_ENABLED_CACHE =
            new java.util.concurrent.ConcurrentHashMap<Class<?>, java.util.Optional<java.lang.reflect.Method>>();

    public static boolean slotEnabled(net.minecraft.container.Slot slot) {
        if (slot == null) return false;
        Class<?> cls = slot.getClass();
        java.util.Optional<java.lang.reflect.Method> m = SLOT_ENABLED_CACHE.get(cls);
        if (m == null) {
            java.lang.reflect.Method found = null;
            for (String name : new String[]{"isEnabled", "method_7682", "doDrawHoveringEffect"}) {
                try {
                    found = cls.getMethod(name);
                    found.setAccessible(true);
                    break;
                } catch (NoSuchMethodException ignored) {
                    try {
                        found = cls.getDeclaredMethod(name);
                        found.setAccessible(true);
                        break;
                    } catch (NoSuchMethodException ignored2) { }
                }
            }
            m = java.util.Optional.ofNullable(found);
            SLOT_ENABLED_CACHE.put(cls, m);
        }
        if (m.isPresent()) {
            try {
                Object res = m.get().invoke(slot);
                if (res instanceof Boolean) return ((Boolean) res).booleanValue();
            } catch (Exception ignored) { }
        }
        return true;
    }

    public static boolean isChunkLoaded(net.minecraft.world.IWorld world, net.minecraft.util.math.BlockPos pos) {
        return world != null && pos != null && world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public static boolean isAccepted(net.minecraft.util.ActionResult result) {
        return result == net.minecraft.util.ActionResult.SUCCESS;
    }

    public static net.minecraft.util.ActionResult useBlock(net.minecraft.block.Block block, net.minecraft.block.BlockState state,
            net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
            net.minecraft.entity.player.PlayerEntity player, net.minecraft.util.Hand hand,
            net.minecraft.util.hit.BlockHitResult hit) {
        return block.activate(state, world, pos, player, hand, hit)
                ? net.minecraft.util.ActionResult.SUCCESS
                : net.minecraft.util.ActionResult.PASS;
    }

    public static net.minecraft.util.ActionResult useBlock(net.minecraft.block.BlockState state,
            net.minecraft.world.World world, net.minecraft.entity.player.PlayerEntity player,
            net.minecraft.util.Hand hand, net.minecraft.util.hit.BlockHitResult hit) {
        return state.activate(world, player, hand, hit)
                ? net.minecraft.util.ActionResult.SUCCESS
                : net.minecraft.util.ActionResult.PASS;
    }

    /** Server-safe replacement for Entity.rayTrace (which is @Environment(CLIENT) on MC 1.14.4). */
    public static net.minecraft.util.hit.BlockHitResult rayTraceLook(net.minecraft.world.World world,
            net.minecraft.entity.Entity entity, double range) {
        net.minecraft.util.math.Vec3d start = new net.minecraft.util.math.Vec3d(
                entity.x, entity.y + entity.getStandingEyeHeight(), entity.z);
        float pitchRad = -entity.pitch * 0.017453292F;
        float yawRad = -entity.yaw * 0.017453292F - (float) Math.PI;
        float cosYaw = net.minecraft.util.math.MathHelper.cos(yawRad);
        float sinYaw = net.minecraft.util.math.MathHelper.sin(yawRad);
        float cosPitch = -net.minecraft.util.math.MathHelper.cos(pitchRad);
        float sinPitch = net.minecraft.util.math.MathHelper.sin(pitchRad);
        net.minecraft.util.math.Vec3d look = new net.minecraft.util.math.Vec3d(
                sinYaw * cosPitch, sinPitch, cosYaw * cosPitch);
        net.minecraft.util.math.Vec3d end = start.add(look.x * range, look.y * range, look.z * range);
        return world.rayTrace(new net.minecraft.world.RayTraceContext(
                start, end, net.minecraft.world.RayTraceContext.ShapeType.OUTLINE,
                net.minecraft.world.RayTraceContext.FluidHandling.NONE, entity));
    }

    /** Server-safe replacement for MathHelper.hsvToRgb (which is @Environment(CLIENT) on MC 1.14.4). */
    public static int hsvToRgb(float hue, float saturation, float value) {
        float h = hue - (float) Math.floor(hue);
        int i = (int) (h * 6.0F) % 6;
        float f = h * 6.0F - i;
        float p = value * (1.0F - saturation);
        float q = value * (1.0F - f * saturation);
        float t = value * (1.0F - (1.0F - f) * saturation);
        float r, g, b;
        switch (i) {
            case 0: r = value; g = t; b = p; break;
            case 1: r = q; g = value; b = p; break;
            case 2: r = p; g = value; b = t; break;
            case 3: r = p; g = q; b = value; break;
            case 4: r = t; g = p; b = value; break;
            default: r = value; g = p; b = q; break;
        }
        int ri = Math.max(0, Math.min(255, (int) (r * 255.0F)));
        int gi = Math.max(0, Math.min(255, (int) (g * 255.0F)));
        int bi = Math.max(0, Math.min(255, (int) (b * 255.0F)));
        return (ri << 16) | (gi << 8) | bi;
    }

    /** Null-safe Block.getDroppedStacks for MC 1.14.4 (avoids MC-153668 NPE when entity is null). */
    public static java.util.List<net.minecraft.item.ItemStack> getDroppedStacks(
            net.minecraft.block.BlockState state, net.minecraft.server.world.ServerWorld world,
            net.minecraft.util.math.BlockPos pos, net.minecraft.block.entity.BlockEntity be,
            net.minecraft.entity.Entity entity, net.minecraft.item.ItemStack tool) {
        net.minecraft.loot.context.LootContext.Builder builder = new net.minecraft.loot.context.LootContext.Builder(world)
                .setRandom(world.random)
                .put(net.minecraft.loot.context.LootContextParameters.POSITION, pos)
                .put(net.minecraft.loot.context.LootContextParameters.TOOL,
                        tool == null ? net.minecraft.item.ItemStack.EMPTY : tool);
        if (be != null) {
            builder.put(net.minecraft.loot.context.LootContextParameters.BLOCK_ENTITY, be);
        }
        if (entity != null) {
            builder.put(net.minecraft.loot.context.LootContextParameters.THIS_ENTITY, entity);
        }
        return state.getDroppedStacks(builder);
    }
}
