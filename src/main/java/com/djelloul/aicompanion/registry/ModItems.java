package com.djelloul.aicompanion.registry;

import com.djelloul.aicompanion.AICompanionMod;
import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, AICompanionMod.MOD_ID);

    public static final RegistryObject<Item> COMPANION_SPAWN_EGG =
            ITEMS.register("companion_spawn_egg", () ->
                    new SpawnEggItem(ModEntities.AI_COMPANION.get(), 0x8A2BE2, 0xFFD700,
                            new Item.Properties().stacksTo(1))
            );

    public static final RegistryObject<Item> COMPANION_COMMAND_TOOL =
            ITEMS.register("companion_command_tool", () ->
                    new Item(new Item.Properties().stacksTo(1).durability(100)) {
                        @Override
                        public Component getName(ItemStack stack) {
                            return Component.translatable("item.aicompanion.companion_command_tool");
                        }
                    }
            );

    public static final RegistryObject<CreativeModeTab> AI_COMPANION_TAB =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AICompanionMod.MOD_ID)
                    .register("ai_companion_tab", () -> CreativeModeTab.builder()
                            .title(Component.translatable("itemGroup.aicompanion"))
                            .icon(() -> new ItemStack(COMPANION_SPAWN_EGG.get()))
                            .displayItems((params, output) -> {
                                output.accept(COMPANION_SPAWN_EGG.get());
                                output.accept(COMPANION_COMMAND_TOOL.get());
                            })
                            .build());
}