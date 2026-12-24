package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerScreenAccess;
import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerScrollHandlers;
import com.kevin2holt.vanillaextras.client.mousetweaks.MouseTweaks;
import com.kevin2holt.vanillaextras.client.mousetweaks.RecipeBookControls;
import com.kevin2holt.vanillaextras.client.shulker.ContainerItemDrag;
import com.kevin2holt.vanillaextras.client.shulker.QuickContainerAccessClient;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Predicate;

// Routes container-screen mouse input through Mouse Tweaks (and the other container features)
// before vanilla sees it, and exposes the screen state they need
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen implements ContainerScreenAccess {
	@Shadow
	@Final
	protected AbstractContainerMenu menu;

	@Shadow
	private boolean isQuickCrafting;

	@Shadow
	@Final
	private List<SlotGroup> slotGroups;


	protected AbstractContainerScreenMixin(Component title) {

		super(title);
	}


	@Shadow
	protected abstract void slotClicked(SlotWidget slotWidget, int slotId, int buttonNum, ContainerInput containerInput);


	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void handleTweakClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> callbackInfo) {

		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		if (ContainerItemDrag.onMouseClicked(screen, event.x(), event.y(), event.button())
			|| MouseTweaks.onMouseClicked(screen, event.x(), event.y(), event.button(), event.hasShiftDown(), doubleClick)) {
			callbackInfo.setReturnValue(true);
		}
	}


	@Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
	private void handleTweakDrag(MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> callbackInfo) {

		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		if (ContainerItemDrag.onMouseDragged(screen, event.x(), event.y()) || MouseTweaks.onMouseDragged(screen, event.x(), event.y())) {
			callbackInfo.setReturnValue(true);
		}
	}


	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void handleTweakRelease(MouseButtonEvent event, CallbackInfoReturnable<Boolean> callbackInfo) {

		// Every handler has to hear about the release, whichever one took the press
		boolean wasContainerDrag = ContainerItemDrag.onMouseReleased();
		boolean wasRecipeClick = RecipeBookControls.onMouseReleased();
		if (MouseTweaks.onMouseReleased() || wasContainerDrag || wasRecipeClick) {
			this.isQuickCrafting = false;
			callbackInfo.setReturnValue(true);
		}
	}


	@ModifyVariable(method = "slotClicked", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int adjustContainerClick(int buttonNum, @Local(argsOnly = true) SlotWidget slotWidget, @Local(argsOnly = true) ContainerInput input) {

		return QuickContainerAccessClient.adjustClick((AbstractContainerScreen<?>) (Object) this, slotWidget, buttonNum, input);
	}


	// Vanilla only inherits this method here, so there is nothing to inject into; this adds the override
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {

		if (ContainerScrollHandlers.handleScroll((AbstractContainerScreen<?>) (Object) this, mouseX, mouseY, scrollY)) {
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}


	@Override
	public AbstractContainerMenu vanillaExtras$getMenu() {

		return this.menu;
	}


	@Override
	public Slot vanillaExtras$getSlotAt(double mouseX, double mouseY) {

		SlotWidget slotWidget = this.findSlotWidget(widget -> widget.isMouseOver(mouseX, mouseY));
		return slotWidget == null ? null : slotWidget.slot();
	}


	@Override
	public void vanillaExtras$clickSlot(Slot slot, int button, ContainerInput input) {

		this.slotClicked(this.findSlotWidget(widget -> widget.slot() == slot), slot.index, button, input);
	}



	@Unique
	private SlotWidget findSlotWidget(Predicate<SlotWidget> condition) {

		for (SlotGroup slotGroup : this.slotGroups) {
			for (SlotWidget slotWidget : slotGroup.children()) {
				if (condition.test(slotWidget)) {
					return slotWidget;
				}
			}
		}

		return null;
	}
}
