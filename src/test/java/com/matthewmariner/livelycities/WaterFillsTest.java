package com.matthewmariner.livelycities;

import net.runelite.api.gameval.ItemID;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Telling a fill from every other inventory change, by counts alone.
 *
 * <p>Each test hands {@link WaterFills} a first reading, which must never count,
 * and then the change under test. The ids are the {@code gameval} constants the
 * class itself uses, so a test here and the class cannot disagree about which
 * bucket is which; {@link #theIdsAreTheOnesJavapShowed} pins the numbers once, so a
 * constant renumbered under us is noticed.
 */
public class WaterFillsTest
{
	private WaterFills fills;

	@Before
	public void setUp()
	{
		fills = new WaterFills();
	}

	/**
	 * Every kind of container, empty to full, one at a time and several at once.
	 *
	 * <p>Mutations: dropping a row from {@code WaterFills.GROUPS} turned that row's
	 * case red; comparing {@code emptied} with {@code filled + 1} turned every case red.
	 */
	@Test
	public void filledFromEmptyIsAFillForEveryKindOfContainer()
	{
		int[][] pairs = {
			{ItemID.BUCKET_EMPTY, ItemID.BUCKET_WATER},
			{ItemID.JUG_EMPTY, ItemID.JUG_WATER},
			{ItemID.VIAL_EMPTY, ItemID.VIAL_WATER},
			{ItemID.BOWL_EMPTY, ItemID.BOWL_WATER},
			{ItemID.WATER_SKIN0, ItemID.WATER_SKIN4},
			{ItemID.WATERING_CAN_0, ItemID.WATERING_CAN_8},
		};
		for (int[] pair : pairs)
		{
			WaterFills one = new WaterFills();
			assertFalse("a first reading is never a fill", one.onInventoryChanged(
				FakeItemContainer.inventory().with(pair[0], 3)));
			assertTrue(pair[0] + " -> " + pair[1] + ", one", one.onInventoryChanged(
				FakeItemContainer.inventory().with(pair[0], 2).with(pair[1], 1)));
			assertTrue(pair[0] + " -> " + pair[1] + ", the other two at once", one.onInventoryChanged(
				FakeItemContainer.inventory().with(pair[1], 3)));
		}
	}

	/**
	 * A part-full waterskin or watering can topped up is a fill: it falls out of its
	 * own level and lands on full.
	 *
	 * <p>Mutation: counting only the first lower id of a row (the empty one) as
	 * "emptied" turned both red.
	 */
	@Test
	public void aPartFullWaterskinOrWateringCanToppedUpIsAFill()
	{
		fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.WATER_SKIN2, 1).with(ItemID.WATER_SKIN4, 1));
		assertTrue("two sips left, topped up", fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.WATER_SKIN4, 2)));

		fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.WATER_SKIN1, 1).with(ItemID.WATER_SKIN3, 1));
		assertTrue("two at different levels, both topped up", fills.onInventoryChanged(
			FakeItemContainer.inventory().with(ItemID.WATER_SKIN4, 2)));

		fills.onInventoryChanged(FakeItemContainer.inventory().with(ItemID.WATERING_CAN_3, 1));
		assertTrue("a can at level 3", fills.onInventoryChanged(
			FakeItemContainer.inventory().with(ItemID.WATERING_CAN_8, 1)));
	}

	/**
	 * The changes a bank, a trade, the ground or a drink make are not fills: only
	 * the empties fall, only the fulls rise, both move the same way, or full becomes
	 * part-full. Nor is a full count that rises by a different amount than the empties
	 * fall.
	 *
	 * <p>Mutations: dropping the {@code emptied == filled} test (any rise counts) made
	 * the withdrawal a fill and this went red; dropping the {@code filled <= 0} guard
	 * made emptying a bucket out (full down one, empty up one: the same amount, the wrong
	 * way) and a change that moved no water container at all into fills, and this went
	 * red.
	 */
	@Test
	public void bankingPickingUpAndDrinkingAreNotFills()
	{
		fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.BUCKET_EMPTY, 3).with(ItemID.BUCKET_WATER, 2));

		assertFalse("only empties fall (deposited)", fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.BUCKET_EMPTY, 1).with(ItemID.BUCKET_WATER, 2)));
		assertFalse("only fulls rise (withdrawn, picked up)", fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.BUCKET_EMPTY, 1).with(ItemID.BUCKET_WATER, 4)));
		assertFalse("both rise", fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.BUCKET_EMPTY, 3).with(ItemID.BUCKET_WATER, 5)));
		assertFalse("full falls and empty rises (emptied out)", fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.BUCKET_EMPTY, 4).with(ItemID.BUCKET_WATER, 4)));
		assertFalse("full rises by one while two empties go", fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.BUCKET_EMPTY, 2).with(ItemID.BUCKET_WATER, 5)));
		assertFalse("no water container moved, something else did", fills.onInventoryChanged(
			FakeItemContainer.inventory().with(ItemID.BUCKET_EMPTY, 2).with(ItemID.BUCKET_WATER, 5)
				.with(ItemID.BUCKET_MILK, 1)));
		assertFalse("everything deposited", fills.onInventoryChanged(FakeItemContainer.inventory()));

		fills.onInventoryChanged(FakeItemContainer.inventory().with(ItemID.WATER_SKIN4, 1));
		assertFalse("a sip from a full waterskin", fills.onInventoryChanged(
			FakeItemContainer.inventory().with(ItemID.WATER_SKIN3, 1)));
	}

	/**
	 * Ids that are not in the table cannot make a fill: noted buckets, the other
	 * bucket contents, the unverified left-hand empty bucket, and anything else.
	 *
	 * <p>Mutation: adding {@code BUCKET_EMPTY_LEFT} to the bucket row made its case a
	 * fill and this went red.
	 */
	@Test
	public void notedOtherContentsAndUnlistedIdsAreIgnored()
	{
		int notedEmpty = 1926;
		int notedWater = 1930;
		fills.onInventoryChanged(FakeItemContainer.inventory().stack(notedEmpty, 5));
		assertFalse("noted", fills.onInventoryChanged(FakeItemContainer.inventory()
			.stack(notedEmpty, 4).stack(notedWater, 1)));

		fills.onInventoryChanged(FakeItemContainer.inventory().with(ItemID.BUCKET_EMPTY, 1));
		assertFalse("a bucket of milk is not water", fills.onInventoryChanged(
			FakeItemContainer.inventory().with(ItemID.BUCKET_MILK, 1)));

		fills.onInventoryChanged(FakeItemContainer.inventory().with(9631, 1));
		assertFalse("BUCKET_EMPTY_LEFT is left out", fills.onInventoryChanged(
			FakeItemContainer.inventory().with(ItemID.BUCKET_WATER, 1)));
	}

	/**
	 * After {@link WaterFills#forget} the next reading is a first reading again — the
	 * inventory the game sends on login or after a hop — however different it is.
	 *
	 * <p>Mutation: an empty {@code forget()} made the change after it a fill and this
	 * went red.
	 */
	@Test
	public void theFirstReadingAfterForgettingIsNeverAFill()
	{
		fills.onInventoryChanged(FakeItemContainer.inventory().with(ItemID.BUCKET_EMPTY, 5));
		fills.forget();
		assertFalse("what arrives on login", fills.onInventoryChanged(FakeItemContainer.inventory()
			.with(ItemID.BUCKET_EMPTY, 4).with(ItemID.BUCKET_WATER, 1)));
		assertTrue("and the change after it is read against it", fills.onInventoryChanged(
			FakeItemContainer.inventory().with(ItemID.BUCKET_EMPTY, 3).with(ItemID.BUCKET_WATER, 2)));

		assertFalse("a missing container is nothing", fills.onInventoryChanged(null));
		assertTrue("and does not cost the reading", fills.onInventoryChanged(
			FakeItemContainer.inventory().with(ItemID.BUCKET_EMPTY, 2).with(ItemID.BUCKET_WATER, 3)));
	}

	/** The numbers {@code javap} printed for the 1.13.2 gameval, written down once. */
	@Test
	public void theIdsAreTheOnesJavapShowed()
	{
		assertEquals(1925, ItemID.BUCKET_EMPTY);
		assertEquals(1929, ItemID.BUCKET_WATER);
		assertEquals(1935, ItemID.JUG_EMPTY);
		assertEquals(1937, ItemID.JUG_WATER);
		assertEquals(229, ItemID.VIAL_EMPTY);
		assertEquals(227, ItemID.VIAL_WATER);
		assertEquals(1923, ItemID.BOWL_EMPTY);
		assertEquals(1921, ItemID.BOWL_WATER);
		assertEquals(1831, ItemID.WATER_SKIN0);
		assertEquals(1829, ItemID.WATER_SKIN1);
		assertEquals(1827, ItemID.WATER_SKIN2);
		assertEquals(1825, ItemID.WATER_SKIN3);
		assertEquals(1823, ItemID.WATER_SKIN4);
		assertEquals(5331, ItemID.WATERING_CAN_0);
		assertEquals(5333, ItemID.WATERING_CAN_1);
		assertEquals(5339, ItemID.WATERING_CAN_7);
		assertEquals(5340, ItemID.WATERING_CAN_8);
		assertEquals("six kinds of container", 6, WaterFills.GROUPS.length);
	}
}
