package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerScreenAccess;
import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerScrollHandlers;
import com.kevin2holt.vanillaextras.client.mousetweaks.MouseTweaks;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

// Routes container-screen mouse input through Mouse Tweaks (and the other container features)
// before vanilla sees it, and exposes the screen state they need
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements ContainerScreenAccess {
	@Shadow
	@Final
	protected AbstractContainerMenu menu;

	@Shadow
	protected boolean isQuickCrafting;

	@Shadow
	@Final
	protected Set<Slot> quickCraftSlots;


	@Shadow
	private Slot getHoveredSlot(double x, double y) {

		throw new AssertionError();
	}


	@Shadow
	protected abstract void slotClicked(Slot slot, int slotId, int buttonNum, ContainerInput containerInput);


	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void handleTweakClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> callbackInfo) {

		if (MouseTweaks.onMouseClicked((AbstractContainerScreen<?>) (Object) this, event.x(), event.y(), event.button(), event.hasShiftDown())) {
			callbackInfo.setReturnValue(true);
		}
	}


	@Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
	private void handleTweakDrag(MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> callbackInfo) {

		if (MouseTweaks.onMouseDragged((AbstractContainerScreen<?>) (Object) this, event.x(), event.y())) {
			callbackInfo.setReturnValue(true);
		}
	}


	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void handleTweakRelease(MouseButtonEvent event, CallbackInfoReturnable<Boolean> callbackInfo) {

		if (MouseTweaks.onMouseReleased((AbstractContainerScreen<?>) (Object) this)) {
			this.isQuickCrafting = false;
			callbackInfo.setReturnValue(true);
		}
	}


	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
	private void handleTweakScroll(double mouseX, double mouseY, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> callbackInfo) {

		if (ContainerScrollHandlers.handleScroll((AbstractContainerScreen<?>) (Object) this, mouseX, mouseY, scrollY)) {
			callbackInfo.setReturnValue(true);
		}
	}


	@Override
	public AbstractContainerMenu vanillaExtras$getMenu() {

		return this.menu;
	}


	@Override
	public Slot vanillaExtras$getSlotAt(double mouseX, double mouseY) {

		return this.getHoveredSlot(mouseX, mouseY);
	}


	@Override
	public void vanillaExtras$clickSlot(Slot slot, int button, ContainerInput input) {

		this.slotClicked(slot, slot.index, button, input);
	}


	@Override
	public void vanillaExtras$cancelQuickCraft() {

		this.isQuickCrafting = false;
		this.quickCraftSlots.clear();
	}


	@Override
	public boolean vanillaExtras$isQuickCraftSpreading() {

		return this.isQuickCrafting && !this.quickCraftSlots.isEmpty();
	}
}
