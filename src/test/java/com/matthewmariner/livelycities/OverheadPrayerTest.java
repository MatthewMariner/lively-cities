package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.EntityRecord;
import com.matthewmariner.livelycities.data.PointRecord;
import java.io.StringReader;
import java.util.UUID;
import net.runelite.api.HeadIcon;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.SpriteID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@code overheadPrayer}: which icon a record names, which sprite frame that is, and what
 * the loader does with a name it does not know or a record that cannot carry one.
 */
public class OverheadPrayerTest
{
	private static final int REGION = 11828;

	/**
	 * The six icons are frames 0 to 5 of {@code SpriteID.HEADICONS_PRAYER}, in the order the
	 * game's own {@link HeadIcon} declares them.
	 *
	 * <p>Two readings, written down in {@link OverheadPrayer}'s javadoc: archive 440 decoded
	 * from OpenRS2 cache #2740 and looked at (sword, arrow, staff, red flare, blue flare,
	 * heart), and {@code HeadIcon}'s ordinals in the 1.13.2 API jar. This pins the second,
	 * because it is the one a test can ask.
	 *
	 * <p>Mutation: swapping Retribution's and Smite's frames turned the {@code HeadIcon}
	 * assertion red for both.
	 */
	@Test
	public void theSixIconsAreTheFramesTheGameDeclaresThemAt()
	{
		assertEquals("the headicon_prayer archive", 440, OverheadPrayer.SPRITE_ARCHIVE);
		assertEquals(SpriteID.HEADICONS_PRAYER, OverheadPrayer.SPRITE_ARCHIVE);

		Object[][] expected = {
			{OverheadPrayer.ProtectMelee, HeadIcon.MELEE},
			{OverheadPrayer.ProtectMissiles, HeadIcon.RANGED},
			{OverheadPrayer.ProtectMagic, HeadIcon.MAGIC},
			{OverheadPrayer.Retribution, HeadIcon.RETRIBUTION},
			{OverheadPrayer.Smite, HeadIcon.SMITE},
			{OverheadPrayer.Redemption, HeadIcon.REDEMPTION},
		};
		assertEquals("every constant is pinned here", OverheadPrayer.values().length, expected.length);
		for (Object[] row : expected)
		{
			OverheadPrayer prayer = (OverheadPrayer) row[0];
			assertEquals(prayer + " is the frame HeadIcon puts it at",
				((HeadIcon) row[1]).ordinal(), prayer.getSpriteFrame());
		}
	}

	/**
	 * A citizen carries the icon it names, matched exactly bar surrounding whitespace, and
	 * says nothing about it. A record without the field carries none.
	 */
	@Test
	public void aCitizenCarriesTheIconItNames()
	{
		try (CapturedLog log = CapturedLog.of(EntityDefinition.class))
		{
			EntityDefinition redeemer = definition(record("StationaryCitizen", " Redemption "));
			assertEquals(OverheadPrayer.Redemption, redeemer.getOverheadPrayer());

			EntityDefinition plain = definition(record("StationaryCitizen", null));
			assertNull(plain.getOverheadPrayer());

			assertTrue("nothing to warn about: " + log.warnings(), log.warnings().isEmpty());
		}
	}

	/**
	 * An unknown name is warned about once, at load, with the names that would have
	 * worked, and the citizen loads without an icon. Case counts, as it does for animation
	 * names.
	 *
	 * <p>Mutation: deleting the warning turned the {@code warned} assertion red.
	 */
	@Test
	public void anUnknownNameWarnsOnceAndCarriesNoIcon()
	{
		try (CapturedLog log = CapturedLog.of(EntityDefinition.class))
		{
			EntityDefinition piety = definition(record("StationaryCitizen", "Piety"));
			assertNull(piety.getOverheadPrayer());
			assertTrue(log.warnings().toString(), log.warned("unknown overheadPrayer 'Piety' — known names are "
				+ "[ProtectMelee, ProtectMissiles, ProtectMagic, Retribution, Smite, Redemption]"));
			assertEquals("once", 1, log.warnings().size());

			log.clear();
			assertNull(definition(record("StationaryCitizen", "redemption")).getOverheadPrayer());
			assertEquals(1, log.warnings().size());
		}
	}

	/**
	 * Scenery does not pray. A crate carrying the field is warned about and drawn without
	 * an icon — the same refusal, in the same place, as a talking crate's remarks.
	 *
	 * <p>Mutation: deleting the {@code isCitizen()} check let the scenery carry Smite and
	 * the {@code assertNull} went red.
	 */
	@Test
	public void sceneryCarriesNoIcon()
	{
		try (CapturedLog log = CapturedLog.of(EntityDefinition.class))
		{
			EntityDefinition crate = definition(record("Scenery", "Smite"));
			assertNull(crate.getOverheadPrayer());
			assertTrue(log.warnings().toString(),
				log.warned("Scenery is not a citizen but carries overheadPrayer 'Smite' — ignoring it"));
		}
	}

	/**
	 * An echo is a stranger derived from a citizen, and an icon is part of who the citizen
	 * is, so it does not carry one; the cycle it stands to, which is part of the body, it
	 * does.
	 *
	 * <p>Mutation: passing {@code source.overheadPrayer} in {@code echoOf} turned the first
	 * assertion red; passing an empty cycle turned the second red.
	 */
	@Test
	public void anEchoTakesTheCycleButNotTheIcon()
	{
		EntityRecord record = record("StationaryCitizen", "Redemption");
		record.animationCycle = new String[]{"CheerLoop", "WaveLoop"};
		EntityDefinition source = definition(record);

		EntityDefinition echo = EntityDefinition.echoOf(source, UUID.randomUUID(),
			new WorldPoint(2966, 3381, 0), 0, new short[0], new short[0], "Passer-by", "A passer-by.", false);

		assertNull("an echo carries no icon", echo.getOverheadPrayer());
		assertEquals("but stands the way its source does", source.getAnimationCycle(), echo.getAnimationCycle());
	}

	/** The field arrives through the real JSON path. */
	@Test
	public void theIconIsReadFromTheRegionFile()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected(), "TestRegionData/");
		String json = "{\"version\": 0.8, \"citizenRoster\": [{\"name\": \"Redeemer\","
			+ " \"entityType\": \"StationaryCitizen\", \"uuid\": \"aaaaaaaa-0000-4000-8000-000000017061\","
			+ " \"worldLocation\": {\"x\": 2965, \"y\": 3380, \"plane\": 0}, \"modelIds\": [100],"
			+ " \"overheadPrayer\": \"Redemption\"}]}";

		RegionDefinition region = loader.parse(new StringReader(json), REGION);
		assertNotNull(region);
		assertEquals(OverheadPrayer.Redemption, region.getEntities().get(0).getOverheadPrayer());
	}

	private static EntityRecord record(String type, String prayer)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = type;
		record.uuid = "88888888-8888-4888-8888-888888888888";
		record.name = "Scenery".equals(type) ? null : "Pilgrim";
		PointRecord at = new PointRecord();
		at.x = 2965;
		at.y = 3380;
		at.plane = 0;
		record.worldLocation = at;
		record.modelIds = new int[]{100};
		record.overheadPrayer = prayer;
		return record;
	}

	private static EntityDefinition definition(EntityRecord record)
	{
		EntityDefinition definition = EntityDefinition.fromRecord(record, REGION);
		assertNotNull(definition);
		return definition;
	}
}
