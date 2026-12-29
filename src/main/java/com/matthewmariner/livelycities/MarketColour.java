package com.matthewmariner.livelycities;

import java.awt.Color;
import javax.annotation.Nullable;

/**
 * The old game's coloured overhead text, for nostalgia-market figures whose player has
 * turned on {@link LivelyCitiesConfig#marketColours()}.
 *
 * <p>The values are the 2004-era client's. The flashes change over every 10 game cycles,
 * 200ms, so a full flash takes 400ms: two and a half a second, which stays under the three
 * a second that accessibility guidance treats as the limit.
 */
enum MarketColour
{
	RED(0xFF0000),
	GREEN(0x00FF00),
	CYAN(0x00FFFF),
	WHITE(0xFFFFFF),
	FLASH1(0xFF0000, 0xFFFF00),
	FLASH2(0x0000FF, 0x00FFFF),
	FLASH3(0x00B000, 0x80FF80),
	GLOW1(0xFF0000, 0xFFFF00, 0x00FF00, 0x00FFFF),
	GLOW2(0xFF0000, 0xFF00FF, 0x0000FF, 0xFF0000),
	GLOW3(0xFFFFFF, 0x00FF00, 0xFFFFFF, 0x00FFFF);

	private static final int FLASH_CYCLES = 10;

	private final Color[] stops;

	MarketColour(int... stops)
	{
		this.stops = new Color[stops.length];
		for (int i = 0; i < stops.length; i++)
		{
			this.stops[i] = new Color(stops[i]);
		}
	}

	/** @return the colour a dataset names, ignoring case, or {@code null} for no such colour */
	@Nullable
	static MarketColour fromName(String name)
	{
		for (MarketColour colour : values())
		{
			if (colour.name().equalsIgnoreCase(name.trim()))
			{
				return colour;
			}
		}
		return null;
	}

	/**
	 * @param cycle    the client's 20ms counter, which times the flashes
	 * @param progress how far through its time on screen the line is, 0 to
	 *                 {@link ChatterEffect#SPAN}, which times the glows
	 */
	Color at(int cycle, int progress)
	{
		if (stops.length == 1)
		{
			return stops[0];
		}
		if (stops.length == 2)
		{
			return stops[Math.floorMod(cycle, 2 * FLASH_CYCLES) < FLASH_CYCLES ? 0 : 1];
		}

		int legs = stops.length - 1;
		int legLength = ChatterEffect.SPAN / legs;
		int leg = Math.min(progress / legLength, legs - 1);
		float t = Math.min(1f, (progress - leg * legLength) / (float) legLength);
		Color from = stops[leg];
		Color to = stops[leg + 1];
		return new Color(
			mix(from.getRed(), to.getRed(), t),
			mix(from.getGreen(), to.getGreen(), t),
			mix(from.getBlue(), to.getBlue(), t));
	}

	private static int mix(int from, int to, float t)
	{
		return Math.round(from + (to - from) * t);
	}
}
