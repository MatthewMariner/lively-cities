package com.matthewmariner.livelycities;

import javax.annotation.Nullable;

/**
 * The moving overhead text of the old game, for nostalgia-market figures.
 *
 * <p>The offsets are the 2004-era client's, taken from a public recreation of it, and
 * {@link ChatterOverlay} is what draws with them. Two clocks go in. {@code cycle} is the
 * client's own 20ms counter and drives the waves, which never end. {@code progress} is how
 * far through its time on screen the line is, 0 to {@link #SPAN}, and drives the scroll
 * and the slide: the old client showed every line for exactly 150 cycles, this plugin
 * shows it for as long as the player asked, and either way the text has to arrive and leave.
 */
enum ChatterEffect
{
	NONE,
	WAVE,
	WAVE2,
	SHAKE,
	SCROLL,
	SLIDE;

	/** The old client's time on screen, in game cycles, and the scale {@code progress} runs on. */
	static final int SPAN = 150;

	/** Half the width, in pixels, of the window {@link #SCROLL} text passes through. */
	static final int SCROLL_HALF_WIDTH = 50;

	private static final int SLIDE_CYCLES = 25;

	/** @return the effect a dataset names, ignoring case, or {@code null} for no such effect */
	@Nullable
	static ChatterEffect fromName(String name)
	{
		for (ChatterEffect effect : values())
		{
			if (effect.name().equalsIgnoreCase(name.trim()))
			{
				return effect;
			}
		}
		return null;
	}

	/** @return whether each character moves on its own and has to be drawn on its own */
	boolean isPerCharacter()
	{
		return this == WAVE || this == WAVE2 || this == SHAKE;
	}

	/** @return how far right of its place character {@code index} is drawn, in pixels */
	int characterX(int index, int cycle)
	{
		return this == WAVE2 ? (int) (Math.sin(index / 5.0 + cycle / 5.0) * 5) : 0;
	}

	/**
	 * @param shown cycles since the line appeared, unscaled: a shake dies away in about a
	 *              second however long the line then stays
	 * @return how far below its place character {@code index} is drawn, in pixels
	 */
	int characterY(int index, int cycle, int shown)
	{
		switch (this)
		{
			case WAVE:
				return (int) (Math.sin(index / 2.0 + cycle / 5.0) * 5);
			case WAVE2:
				return (int) (Math.sin(index / 3.0 + cycle / 5.0) * 5);
			case SHAKE:
				return (int) (Math.sin(index / 1.5 + cycle) * Math.max(0, 7 - shown / 8.0));
			default:
				return 0;
		}
	}

	/** @return where scrolling text starts, in pixels right of the window's centre */
	static int scrollX(int progress, int textWidth)
	{
		return SCROLL_HALF_WIDTH - progress * (textWidth + 2 * SCROLL_HALF_WIDTH) / SPAN;
	}

	/** @return how far below its place sliding text is: in from above, out below */
	static int slideY(int progress)
	{
		if (progress < SLIDE_CYCLES)
		{
			return progress - SLIDE_CYCLES;
		}
		return Math.max(0, progress - (SPAN - SLIDE_CYCLES));
	}

	/** @return {@code shown} of {@code dwell} cycles on the scale of {@link #SPAN}, never past it */
	static int progress(int shown, int dwell)
	{
		return dwell <= 0 ? SPAN : Math.min(SPAN, shown * SPAN / dwell);
	}
}
