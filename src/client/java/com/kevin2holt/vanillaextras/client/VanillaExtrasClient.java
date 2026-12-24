package com.kevin2holt.vanillaextras.client;

import com.kevin2holt.vanillaextras.client.beacon.BeaconScreenOptions;
import com.kevin2holt.vanillaextras.client.refill.AutoRefillClient;
import com.kevin2holt.vanillaextras.client.refill.AutoRefillSettingsPage;
import com.kevin2holt.vanillaextras.client.refill.RemainingCount;
import com.kevin2holt.vanillaextras.client.torch.PickaxeTorchSettingsPage;
import com.kevin2holt.vanillaextras.client.mousetweaks.MouseTweaksSettingsPage;
import com.kevin2holt.vanillaextras.client.mousetweaks.RecipeBookControls;
import com.kevin2holt.vanillaextras.client.keys.KeyboardLayout;
import com.kevin2holt.vanillaextras.client.keys.ModKeys;
import com.kevin2holt.vanillaextras.client.movement.MovementInput;
import com.kevin2holt.vanillaextras.client.movement.MovementSettingsPages;
import com.kevin2holt.vanillaextras.client.toolsaver.ToolSaverClient;
import com.kevin2holt.vanillaextras.client.zoom.Zoom;
import com.kevin2holt.vanillaextras.client.placement.AccurateBlockPlacement;
import com.kevin2holt.vanillaextras.client.datacommand.DataCommandTools;
import com.kevin2holt.vanillaextras.client.sound.SoundMuffler;
import com.kevin2holt.vanillaextras.client.account.AccountReLogin;
import com.kevin2holt.vanillaextras.client.shulker.QuickContainerAccessClient;
import com.kevin2holt.vanillaextras.client.guifixes.GuiFixesClient;
import net.fabricmc.api.ClientModInitializer;

public class VanillaExtrasClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {

		// Client-only setup (renderers, keybinds, screens) goes here
		ServerFeatures.register();
		PlayerOptionsSender.register();
		ModKeys.register();
		KeyboardLayout.register();
		MouseTweaksSettingsPage.register();
		RecipeBookControls.register();
		MovementInput.register();
		MovementSettingsPages.register();
		Zoom.register();
		AccurateBlockPlacement.register();
		DataCommandTools.register();
		SoundMuffler.register();
		AccountReLogin.register();
		QuickContainerAccessClient.register();
		GuiFixesClient.register();
		ToolSaverClient.register();
		AutoRefillClient.register();
		RemainingCount.register();
		AutoRefillSettingsPage.register();
		PickaxeTorchSettingsPage.register();
		BeaconScreenOptions.register();
	}
}
