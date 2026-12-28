package com.ic2port.fabric.v26;

import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.util.ItemNbt1206;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Special crafting recipe combining an electric chestplate, a jetpack,
 * and a {@code jetpack_attachment_plate} to set {@code jetpackAttached=true}.
 */
public final class JetpackAttachRecipe1201 extends CustomRecipe {
    public static final RecipeSerializer<JetpackAttachRecipe1201> SERIALIZER =
            new RecipeSerializer<>(
                    com.mojang.serialization.MapCodec.unit(new JetpackAttachRecipe1201()),
                    net.minecraft.network.codec.StreamCodec.unit(new JetpackAttachRecipe1201()));

    public JetpackAttachRecipe1201() {
        super();
    }

    @Override
    public boolean matches(CraftingInput inventory, Level world) {
        return findIngredients(inventory) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput inventory) {
        MatchedIngredients matched = findIngredients(inventory);
        if (matched == null) return ItemStack.EMPTY;
        ItemStack result = matched.chest.copy();
        result.setCount(1);
        ElectricArmorItem1201.setJetpackAttached(result, true);
        String jetpackPath = BuiltInRegistries.ITEM.getKey(matched.jetpack.getItem()).getPath();
        int fuel = ElectricArmorItem1201.getFuel(matched.jetpack);
        if (fuel > 0) ElectricArmorItem1201.addFuel(result, fuel);
        if ("electric_jetpack".equals(jetpackPath)) {
            ItemNbt1206.putBoolean(result, "jetpackElectric", true);
            long jEu = ChargeableItem1201.charge(matched.jetpack);
            if (jEu > 0) {
                if (result.getItem() instanceof ElectricArmorItem1201 armor && armor.spec().isElectric()) {
                    ElectricArmorItem1201.setCharge(result, ElectricArmorItem1201.charge(result) + jEu);
                } else {
                    ChargeableItem1201.setCharge(result, jEu);
                }
            }
        } else {
            ItemNbt1206.putBoolean(result, "jetpackElectric", false);
        }
        return result;
    }

    private record MatchedIngredients(ItemStack chest, ItemStack jetpack) { }

    private static MatchedIngredients findIngredients(CraftingInput inv) {
        ItemStack chest = null;
        ItemStack jetpack = null;
        String jetpackPath = null;
        boolean hasPlate = false;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            Identifier itemId = BuiltInRegistries.ITEM.getKey(st.getItem());
            boolean isIc2 = "ic2port".equals(itemId.getNamespace());
            String path = itemId.getPath();
            if (isIc2 && ("jetpack_attachment_plate".equals(path) || "electric_jetpack_attachment_plate".equals(path))) {
                if (hasPlate) return null;
                hasPlate = true;
            } else if (isIc2 && ("jetpack".equals(path) || "electric_jetpack".equals(path))) {
                if (jetpack != null) return null;
                jetpack = st;
                jetpackPath = path;
            } else if (!st.is(net.minecraft.world.item.Items.ELYTRA)
                    && st.has(net.minecraft.core.component.DataComponents.EQUIPPABLE)
                    && st.get(net.minecraft.core.component.DataComponents.EQUIPPABLE).slot() == net.minecraft.world.entity.EquipmentSlot.CHEST
                    && !(isIc2 && ("quantum_chestplate".equals(path)
                            || "hazmat_chestplate".equals(path)
                            || "hazmat_suit_piece".equals(path)))
                    && !ElectricArmorItem1201.isJetpackAttached(st)) {
                if (st.getItem() instanceof ElectricArmorItem1201 ea) {
                    ArmorCatalog.ArmorSpec sp = ea.spec();
                    if (sp.hasEffect(ArmorCatalog.Effect.FLIGHT)
                            || sp.hasEffect(ArmorCatalog.Effect.FUEL_FLIGHT)
                            || sp.hasEffect(ArmorCatalog.Effect.PACK_CHARGE)
                            || sp.hasEffect(ArmorCatalog.Effect.CF_SUPPLY)) {
                        return null;
                    }
                }
                if (chest != null) return null;
                chest = st;
            } else {
                return null;
            }
        }
        if (chest == null || jetpack == null || !hasPlate) return null;
        return new MatchedIngredients(chest, jetpack);
    }

    public boolean fits(int width, int height) { return width * height >= 3; }
    @Override public RecipeSerializer<JetpackAttachRecipe1201> getSerializer() { return SERIALIZER; }
}
