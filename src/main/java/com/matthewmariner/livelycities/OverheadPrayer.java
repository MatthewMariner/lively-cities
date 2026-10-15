package com.matthewmariner.livelycities;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.runelite.api.gameval.SpriteID;

/**
 * The overhead prayer icons a record may name in {@code "overheadPrayer"}, each bound to
 * the frame of the game's own headicon sprite that draws it.
 *
 * <p><b>The archive.</b> {@link SpriteID#HEADICONS_PRAYER} = 440 in the 1.13.2 API jar
 * ({@code javap -p -constants net.runelite.api.gameval.SpriteID}); OpenRS2 cache #2740's
 * sprite gameval table (gameval archive 12) names archive 440 {@code headicons_prayer}, so
 * the constant and the cache agree. The gameval class carries no per-frame constants for
 * this archive, which is why the frame numbers below are written here.
 *
 * <p><b>The frames.</b> Archive 440 decodes to 24 frames, every one 25 x 25 pixels with no
 * offset. Rendered side by side, frames 0 to 5 are a sword, an arrow, a staff, a red
 * flare, a blue flare and a heart: Protect from Melee, Protect from Missiles, Protect from
 * Magic, Retribution, Smite and Redemption. That is also the declaration order of
 * {@code net.runelite.api.HeadIcon} ({@code MELEE, RANGED, MAGIC, RETRIBUTION, SMITE,
 * REDEMPTION, ...}, ordinals 0 to 5 in the 1.13.2 bytecode), which is the enum the client
 * builds from a player's prayer headicon index. Two independent readings, one answer.
 *
 * <p>Only these six. The archive goes on into combined and deflect icons, and Wrath and
 * Soul Split, but nothing here has a use for them yet and an icon nobody has looked at is
 * not one to ship.
 *
 * <p>Names are matched exactly, like {@link LivelyAnimation}'s: {@link #fromName} trims
 * surrounding whitespace and nothing else, and an unknown name is {@code null}, never an
 * exception.
 */
public enum OverheadPrayer
{
	ProtectMelee(0),
	ProtectMissiles(1),
	ProtectMagic(2),
	Retribution(3),
	Smite(4),
	Redemption(5);

	/** The sprite archive every constant is a frame of. */
	static final int SPRITE_ARCHIVE = SpriteID.HEADICONS_PRAYER;

	private static final Map<String, OverheadPrayer> BY_NAME = new HashMap<>();

	static
	{
		for (OverheadPrayer prayer : values())
		{
			BY_NAME.put(prayer.name(), prayer);
		}
	}

	private final int spriteFrame;

	OverheadPrayer(int spriteFrame)
	{
		this.spriteFrame = spriteFrame;
	}

	/**
	 * @return the frame of {@link #SPRITE_ARCHIVE} that draws this icon
	 */
	int getSpriteFrame()
	{
		return spriteFrame;
	}

	/**
	 * @param name the name as stored in the region JSON, may be null
	 * @return the matching constant, or {@code null} if the name is missing, blank or
	 * unknown. Never throws.
	 */
	@Nullable
	static OverheadPrayer fromName(@Nullable String name)
	{
		if (name == null)
		{
			return null;
		}

		String trimmed = name.trim();
		if (trimmed.isEmpty())
		{
			return null;
		}

		return BY_NAME.get(trimmed);
	}
}
