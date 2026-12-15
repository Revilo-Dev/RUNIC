package net.revilodev.runic.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;



public final class EtchingTableRecipeSerializer {
    public static final RecipeSerializer<EtchingTableRecipe> INSTANCE = new RecipeSerializer<>(
            EtchingTableRecipe.CODEC,
            EtchingTableRecipe.STREAM_CODEC
    );

    private EtchingTableRecipeSerializer() {
    }
}
