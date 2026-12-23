package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.collect.AutoCollect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

// Auto-Collect: fills collect boxes before vanilla's pickup puts the rest in the inventory
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
	@Shadow
	private int pickupDelay;

	@Shadow
	private @Nullable UUID target;


	@Shadow
	public abstract ItemStack getItem();


	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void collectIntoBoxes(Player player, CallbackInfo ci) {

		if (!(player instanceof ServerPlayer serverPlayer) || this.pickupDelay != 0 || (this.target != null && !this.target.equals(player.getUUID()))) {
			return;
		}
		if (!AutoCollect.isActiveFor(serverPlayer)) {
			return;
		}

		ItemEntity self = (ItemEntity) (Object) this;
		ItemStack stack = this.getItem();
		int startCount = stack.getCount();
		int moved = AutoCollect.collect(serverPlayer, stack);
		if (moved <= 0) {
			return;
		}

		if (stack.isEmpty()) {
			// Fully collected: finish the pickup the way vanilla would
			player.take(self, startCount);
			self.discard();
			stack.setCount(startCount);
			player.awardStat(Stats.ITEM_PICKED_UP.get(stack.getItem()), startCount);
			player.onItemPickup(self);
			ci.cancel();
			return;
		}

		// Partly collected: vanilla picks up the rest; count the collected part here
		player.awardStat(Stats.ITEM_PICKED_UP.get(stack.getItem()), moved);
		self.setItem(stack.copy());
	}
}
