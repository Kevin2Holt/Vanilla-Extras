package com.kevin2holt.vanillaextras.client.guifixes;

// Remembers points a bar just lost, so they can flash in place a couple of times before they go
public final class LossFlash {
	private static final int BLINK_TICKS = 4;// how long each on or off phase lasts
	private static final int FLASH_TICKS = BLINK_TICKS * 5;// on, off, on, off, on

	private int points;
	private int flashPoints;// what the bar held before the loss
	private int ticksLeft;


	public void update(int currentPoints) {

		if (this.ticksLeft > 0) {
			this.ticksLeft--;
		}
		if (currentPoints < this.points) {
			// Another hit during a flash keeps the older, larger amount
			this.flashPoints = this.ticksLeft > 0 ? Math.max(this.flashPoints, this.points) : this.points;
			this.ticksLeft = FLASH_TICKS;
		} else if (currentPoints >= this.flashPoints) {
			this.ticksLeft = 0;
		}
		this.points = currentPoints;
	}


	public void reset(int currentPoints) {

		this.points = currentPoints;
		this.ticksLeft = 0;
	}


	// The most points the bar has to make room for right now
	public int getSpan(int currentPoints) {

		return this.ticksLeft > 0 ? Math.max(this.flashPoints, currentPoints) : currentPoints;
	}


	// How many points to draw this frame: the lost ones are included during each "on" phase
	public int getShownPoints(int currentPoints) {

		boolean isLitPhase = this.ticksLeft > 0 && (this.ticksLeft - 1) / BLINK_TICKS % 2 == 0;
		return isLitPhase ? this.getSpan(currentPoints) : currentPoints;
	}
}
