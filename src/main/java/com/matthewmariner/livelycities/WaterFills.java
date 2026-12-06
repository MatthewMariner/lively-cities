package com.matthewmariner.livelycities;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.ItemID;

/**
 * Tells, from the player's own inventory, when they have just filled something
 * with water.
 *
 * <p><b>What it reads, and all it reads:</b> how many of {@link #GROUPS}' item ids
 * the inventory holds, compared with the last time it changed. A fill is a
 * full-water item's count rising by some {@code k} while the empty or part-full
 * items of the same kind fall by exactly {@code k} in the same change — a bucket
 * becoming a bucket of water, a half-drunk waterskin topped up, a watering can at
 * any level refilled. Nothing else qualifies: banking or picking up a bucket of
 * water raises the full count with no empty falling, depositing empties lowers them
 * with no full rising, and drinking from a waterskin goes the other way. It is the
 * game's own result, read after the server has said so, rather than a click that
 * might not have filled anything.
 *
 * <p><b>Where the player is, is not this class's question.</b> It says "a fill
 * happened"; {@link QueueComplaints} decides whether that was at a queue's water,
 * and everywhere else nothing comes of it. Nothing is stored beyond the last counts,
 * nothing is sent anywhere, and the counts are forgotten on login, hop and logout
 * ({@link #forget}), so the inventory the game sends on arrival is a first reading
 * and never a fill.
 *
 * <p>The ids are {@code gameval} constants, each confirmed with {@code javap} against
 * the runelite-api the build pins. Noted items have ids of their own and are not
 * here, so a noted bucket cannot look like a fill. {@code BUCKET_EMPTY_LEFT} (9631)
 * is a gameval name with no evidence it is ever an inventory item, so it is left out.
 */
final class WaterFills
{
	/**
	 * Each row is one kind of container: the full-water id first, then every id it
	 * can be filled from.
	 */
	static final int[][] GROUPS = {
		{ItemID.BUCKET_WATER, ItemID.BUCKET_EMPTY},
		{ItemID.JUG_WATER, ItemID.JUG_EMPTY},
		{ItemID.VIAL_WATER, ItemID.VIAL_EMPTY},
		{ItemID.BOWL_WATER, ItemID.BOWL_EMPTY},
		{ItemID.WATER_SKIN4, ItemID.WATER_SKIN0, ItemID.WATER_SKIN1, ItemID.WATER_SKIN2, ItemID.WATER_SKIN3},
		{ItemID.WATERING_CAN_8, ItemID.WATERING_CAN_0, ItemID.WATERING_CAN_1, ItemID.WATERING_CAN_2,
			ItemID.WATERING_CAN_3, ItemID.WATERING_CAN_4, ItemID.WATERING_CAN_5, ItemID.WATERING_CAN_6,
			ItemID.WATERING_CAN_7},
	};

	/** Item id to its {@code {group, position}} in {@link #GROUPS}. */
	private static final Map<Integer, int[]> SLOT = new HashMap<>();

	static
	{
		for (int g = 0; g < GROUPS.length; g++)
		{
			for (int i = 0; i < GROUPS[g].length; i++)
			{
				SLOT.put(GROUPS[g][i], new int[]{g, i});
			}
		}
	}

	/** The counts at the last change, by group and position; {@code null} until there is one. */
	@Nullable
	private int[][] last;

	/**
	 * Takes the inventory as it is now, compares it with the last reading, and keeps
	 * it as the next comparison.
	 *
	 * @param inventory the inventory container from {@code ItemContainerChanged}
	 * @return true if this change filled at least one container with water; false for
	 * every other change, and always for the first reading after {@link #forget}
	 */
	boolean onInventoryChanged(@Nullable ItemContainer inventory)
	{
		if (inventory == null)
		{
			return false;
		}

		int[][] now = count(inventory);
		int[][] before = last;
		last = now;
		if (before == null)
		{
			return false;
		}

		for (int g = 0; g < GROUPS.length; g++)
		{
			int filled = now[g][0] - before[g][0];
			if (filled <= 0)
			{
				continue;
			}

			int emptied = 0;
			for (int i = 1; i < GROUPS[g].length; i++)
			{
				emptied += before[g][i] - now[g][i];
			}
			if (emptied == filled)
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * Drops the last reading, so the next change is a first reading. Called on
	 * login, hop and logout, and when the plugin starts or stops.
	 */
	void forget()
	{
		last = null;
	}

	private static int[][] count(ItemContainer inventory)
	{
		int[][] counts = new int[GROUPS.length][];
		for (int g = 0; g < GROUPS.length; g++)
		{
			counts[g] = new int[GROUPS[g].length];
		}

		Item[] items = inventory.getItems();
		if (items == null)
		{
			return counts;
		}
		for (Item item : items)
		{
			if (item == null)
			{
				continue;
			}
			int[] slot = SLOT.get(item.getId());
			if (slot != null)
			{
				counts[slot[0]][slot[1]] += Math.max(0, item.getQuantity());
			}
		}
		return counts;
	}
}
