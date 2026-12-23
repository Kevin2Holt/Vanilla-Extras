package com.kevin2holt.vanillaextras.client.shulker;

import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

// A grid of a shulker box's (or the ender chest's) contents, shown in the item's tooltip.
// `nested` is the contents of the selected shulker box when viewing an ender chest.
public record ContainerPreviewTooltip(List<ItemStack> items, int selectedIndex, @Nullable Component nestedTitle, @Nullable ContainerPreviewTooltip nested) implements TooltipComponent {
}
