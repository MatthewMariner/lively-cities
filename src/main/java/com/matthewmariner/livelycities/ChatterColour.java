package com.matthewmariner.livelycities;

import java.awt.Color;

/**
 * What colour a citizen's overhead line is drawn in. The player's choice, and the
 * only part of the "this is not a real NPC" signalling that is.
 *
 * <p>{@link #MAGENTA} is the default and is what the plugin has always drawn: the
 * same {@code ff66ff} as the right-click menu, a colour the game never uses for a
 * real target. {@link #YELLOW} is opt-in for people who want the street to look like
 * the game's own overhead chat. It is the client's overhead yellow, {@code ffff00},
 * so a citizen's line stops being distinguishable from a real NPC's by colour alone.
 * That is exactly the trade the old "not configurable" rule existed to prevent, which
 * is why {@link #YELLOW} comes with a marker: {@link #hasMarker()} is true, and the
 * overlay draws a small {@link ChatterOverlay#MARKER} in {@link CitizenLabel#FAKE_COLOUR}
 * in front of every line. A player who looks closely can still tell, and so can a
 * bystander, which is the property the hub reviewers and the predecessor's removal
 * were about.
 *
 * <p>{@link LivelyCitiesConfig#marketColours()} can give a nostalgia-market seller's own
 * lines other colours, and brings the marker with it for the same reason.
 *
 * <p>Nothing else is user-settable. The menu target colour is fixed in
 * {@link CitizenLabel}, because that is where a mistaken click would happen; this
 * setting never reaches it.
 */
public enum ChatterColour
{
	/** The plugin's own colour, as it has always been. The default. */
	MAGENTA("Magenta", CitizenLabel.FAKE_COLOUR, false),

	/** The game's overhead yellow, with the plugin's marker kept in front. */
	YELLOW("Yellow, like the game", new Color(0xFFFF00), true);

	private final String label;
	private final Color textColour;
	private final boolean marker;

	ChatterColour(String label, Color textColour, boolean marker)
	{
		this.label = label;
		this.textColour = textColour;
		this.marker = marker;
	}

	/** @return the colour the line of text itself is drawn in. */
	public Color getTextColour()
	{
		return textColour;
	}

	/** @return whether a magenta {@link ChatterOverlay#MARKER} goes before each line. */
	public boolean hasMarker()
	{
		return marker;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
