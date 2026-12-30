package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.EntityRecord;
import com.matthewmariner.livelycities.data.MergedObjectRecord;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.runelite.api.Point;
import net.runelite.api.WorldType;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The nostalgia markets (NOTICE item 21): the switch, the tiers, the calling and the
 * shipped records.
 *
 * <p>Mutations run on 2026-12-28, each red here: the {@code nostalgiaAllowed} gate removed or
 * the setting ignored, {@code CrowdDensity.reaches} flipped or skipped, an unknown
 * density read as Sparse, a market source allowed to seed echoes, the seller's ground check
 * removed, {@code cloneColors} or the recolour dropped from a merged part, the market filling
 * from the street's count or with no cap of its own, its cadence ignoring the dial, a colour
 * drawn without the setting, a coloured line with no marker, the clip not restored, an effect
 * on a haggle, a still wave, and "Not a real player." cut from one seller. The ground check
 * had no test until that run came back green.
 *
 * <p>Run on 2026-12-29 after a review found eleven that stayed green, each red here since: the
 * marker drawn only beside a seller's own colour, the market timed without the dial or given
 * the street's dwell, a wide clip, the first drawn cycle kept from the last line, a flash every
 * cycle, a frozen glow, the recolour length guard removed, an unknown effect read as a wave, a
 * shake that never dies, a slide that never leaves, progress ignoring the dwell, a haggle
 * counted against either budget, a buyer held to the ground check, a seller that does not wait
 * for a slot, waits nearest first, does not pause, or never uses up its turn.
 */
public class NostalgiaMarketTest
{
	private static final int VARROCK = 12853;
	private static final WorldPoint PLAYER = new WorldPoint(3220, 3420, 0);

	private final FakeClient client = new FakeClient();
	private final FakeRegions regions = new FakeRegions();
	private final FakeConfig config = new FakeConfig();
	private EntityScene scene;
	private FakeWorldView view;

	@Before
	public void setUp()
	{
		scene = new EntityScene(client, regions, config, config.overrides());
		view = FakeWorldView.around(PLAYER, VARROCK);
	}

	// --- the switch ------------------------------------------------------------

	@Test
	public void aFreshInstallShowsTheMarketAndTheSwitchSendsItHome()
	{
		EntityDefinition seller = seller(3221, 3421, "Sparse");
		EntityDefinition citizen = regions.citizen(VARROCK, 3223, 3421, 0);
		spawn(seller, citizen);

		assertTrue("on until the player unticks it", active(seller));

		config.setNostalgiaScenes(false);
		scene.onSettingsChanged(PLAYER, view);
		assertFalse("off on the click", active(seller));
		assertTrue("and the townsfolk are not part of it", active(citizen));

		config.setNostalgiaScenes(true);
		scene.onSettingsChanged(PLAYER, view);
		assertTrue("and back on the click", active(seller));
	}

	/**
	 * Edgeville's crowd stays away wherever a real player killer could be standing beside it;
	 * its townsfolk and every other scene do not. Mutations run on 2026-12-30, each red here:
	 * the world check removed, the city check removed, the nostalgia check removed.
	 */
	@Test
	public void edgevillesCrowdStaysAwayOnPvpWorlds()
	{
		final int edgeville = 12342;
		final WorldPoint ditch = new WorldPoint(3092, 3515, 0);
		EntityDefinition pker = regions.market(edgeville, regions.marketRecord(3092, 3517, "Sparse", "Pking"));
		EntityDefinition local = regions.citizen(edgeville, 3094, 3512, 0);
		regions.file(edgeville, pker, local);
		FakeWorldView edge = FakeWorldView.around(ditch, edgeville);
		scene.syncRegions(edge);
		VisibilityPasses.settle(scene, ditch, edge);
		assertTrue("on an ordinary world", active(pker));

		for (WorldType type : new WorldType[]{WorldType.PVP, WorldType.DEADMAN})
		{
			client.getWorldType().add(type);
			scene.onSettingsChanged(ditch, edge);
			assertFalse(type + " hides the crowd", active(pker));
			assertTrue(type + " keeps the townsfolk", active(local));

			client.getWorldType().remove(type);
			scene.onSettingsChanged(ditch, edge);
			assertTrue("and they are back after " + type, active(pker));
		}

		EntityDefinition seller = seller(3221, 3421, "Sparse");
		client.getWorldType().add(WorldType.PVP);
		spawn(seller);
		assertTrue("Varrock's market is not a PK crowd", active(seller));
	}

	@Test
	public void theMarketNeedsItsCityToo()
	{
		EntityDefinition seller = seller(3221, 3421, "Sparse");
		config.setNostalgiaScenes(true).disableOnly(City.VARROCK);
		spawn(seller);
		assertFalse(active(seller));
	}

	/** A tile the live collision map refuses costs the market a seller, not the player a figure in a wall. */
	@Test
	public void aSellerOnBlockedGroundIsNotShown()
	{
		EntityDefinition blocked = seller(3221, 3421, "Sparse");
		EntityDefinition clear = seller(3223, 3421, "Sparse");
		view.block(blocked.getWorldLocation());
		config.setNostalgiaScenes(true);
		spawn(blocked, clear);
		assertFalse(active(blocked));
		assertTrue(active(clear));
	}

	// --- the tiers ---------------------------------------------------------------

	@Test
	public void eachDensityAddsToTheOneBelowIt()
	{
		EntityDefinition[] sellers = {seller(3221, 3421, "Sparse"), seller(3223, 3421, "Normal"),
			seller(3225, 3421, "Full"), seller(3227, 3421, "Crowded")};
		config.setNostalgiaScenes(true);
		spawn(sellers);

		CrowdDensity[] levels = {CrowdDensity.SPARSE, CrowdDensity.NORMAL, CrowdDensity.FULL,
			CrowdDensity.CROWDED};
		for (int level = 0; level < levels.length; level++)
		{
			config.setCrowdDensity(levels[level]);
			scene.onSettingsChanged(PLAYER, view);
			for (int tier = 0; tier < sellers.length; tier++)
			{
				assertEquals("tier " + tier + " at " + levels[level], tier <= level,
					active(sellers[tier]));
			}
		}
	}

	/** A typo has to cost a seller its place at the quiet levels, never put one in for everybody. */
	@Test
	public void anUnknownDensityIsStillAMarketFigureAndTheRarestKind()
	{
		EntityDefinition seller = seller(3221, 3421, "Plenty");
		assertTrue(seller.isNostalgia());
		assertEquals(CrowdDensity.CROWDED, seller.getNostalgiaDensity());
		assertFalse("and a record without the field is not one",
			regions.citizen(VARROCK, 3223, 3421, 0).isNostalgia());
	}

	@Test
	public void aSellerSeedsNoEcho()
	{
		EntityRecord record = regions.marketRecord(3221, 3421, "Sparse");
		record.modelRecolorFind = new int[]{8741, 25238, 4626};
		record.modelRecolorReplace = new int[]{100, 200, 300};
		EntityDefinition seller = regions.market(VARROCK, record);
		record.nostalgiaDensity = null;
		record.uuid = UUID.randomUUID().toString();
		EntityDefinition citizen = regions.market(VARROCK, record);

		assertFalse("the same record without the tier does seed, or this asks nothing",
			CitizenEcho.echoesOfRegion(Collections.singletonList(citizen)).isEmpty());
		assertTrue(CitizenEcho.echoesOfRegion(Collections.singletonList(seller)).isEmpty());
	}

	// --- the worn item's own colour ----------------------------------------------

	@Test
	public void aMergedPartsColourTouchesThatPartOnly()
	{
		EntityRecord record = regions.marketRecord(3221, 3421, "Sparse");
		MergedObjectRecord hat = new MergedObjectRecord();
		hat.objectId = 187;
		hat.recolorFind = new int[]{926};
		hat.recolorReplace = new int[]{43968};
		record.mergedObjects = Collections.singletonList(hat);
		config.setNostalgiaScenes(true);
		spawn(regions.market(VARROCK, record));

		assertEquals("its own copy of the colours first: the loaded ones are shared",
			Arrays.asList("cloneColors", "recolor 926->" + (short) 43968), client.lastLoaded(187).calls());
		assertTrue("the body is left alone", client.lastLoaded(100).calls().isEmpty());
	}

	// --- the calling ----------------------------------------------------------------

	/**
	 * A loud market must not use up the townsfolk's budget, and has one of its own.
	 */
	@Test
	public void theMarketCallsOftenAndInsideItsOwnBudget()
	{
		List<EntityDefinition> all = new ArrayList<>();
		for (int i = 0; i < 20; i++)
		{
			all.add(seller(3212 + i % 5 * 2, 3414 + i / 5 * 2, "Sparse", "Selling lobs"));
		}
		EntityDefinition citizen = regions.talker(VARROCK, 3224, 3421, "Busy today.");
		all.add(citizen);
		config.setNostalgiaScenes(true).setMaxConcurrentRemarks(1);
		spawn(all.toArray(new EntityDefinition[0]));

		int most = 0;
		boolean citizenSpoke = false;
		Set<UUID> heard = new HashSet<>();
		for (int tick = 0; tick < 1000; tick++)
		{
			scene.onGameTick(PLAYER, view);
			int talking = 0;
			for (EntityDefinition definition : all)
			{
				if (!scene.wrapperFor(definition).getRemarks().isTalking())
				{
					continue;
				}
				if (definition == citizen)
				{
					citizenSpoke = true;
					continue;
				}
				talking++;
				heard.add(definition.getUuid());
			}
			most = Math.max(most, talking);
		}

		assertEquals("a busy market fills its slots and stops there",
			CitizenChatter.MARKET_MAX_CONCURRENT, most);
		assertTrue("a full market does not silence the street", citizenSpoke);
		assertEquals("and every seller gets a turn", 20, heard.size());
	}

	/**
	 * The shipped markets, haggles and all, at both ends of the chatter dials: every seller in
	 * earshot is heard, those outside a haggle get about the same number of calls, and turning
	 * the chatter up never makes them quieter. A review simulation found the first version failing this: the
	 * haggles held the market's own slots, and nearest-first starved whoever stood further off.
	 */
	@Test
	public void everyShippedSellerIsHeardWhateverTheDialsSay()
	{
		int[][] dials = {{100, 8}, {100, 30}, {30, 8}, {10, 8}, {10, 30}, {600, 8}};
		for (int regionId : new int[]{12597, 11828})
		{
			RegionDefinition region = shipped(regionId);
			WorldPoint player = null;
			Set<UUID> hagglers = new HashSet<>();
			for (ConversationDefinition haggle : region.getConversations())
			{
				haggle.getLines().forEach(line -> hagglers.add(line.getSpeaker()));
				for (EntityDefinition figure : region.getEntities())
				{
					if (figure.isNostalgia() && figure.getUuid().equals(haggle.getLines().get(0).getSpeaker()))
					{
						player = figure.getWorldLocation();
					}
				}
			}
			assertNotNull("no haggle to stand by", player);

			for (int[] dial : dials)
			{
				FakeClient shippedClient = new FakeClient().withShippedNpcAppearances();
				FakeRegions files = new FakeRegions();
				files.file(regionId, region.getEntities(), region.getConversations());
				FakeConfig settings = new FakeConfig();
				settings.setNostalgiaScenes(true).setCrowdDensity(CrowdDensity.CROWDED);
				settings.setRemarkIntervalTicks(dial[0]);
				settings.setRemarkDwellTicks(dial[1]);
				EntityScene shippedScene = new EntityScene(shippedClient, files, settings, settings.overrides());
				FakeWorldView shippedView = FakeWorldView.around(player, regionId);
				shippedScene.syncRegions(shippedView);
				VisibilityPasses.settle(shippedScene, player, shippedView);

				Map<String, Integer> calls = new TreeMap<>();
				List<EntityDefinition> near = new ArrayList<>();
				for (EntityDefinition figure : region.getEntities())
				{
					if (figure.isNostalgia() && figure.getRoute() == null && RenderPolicy.tileDistance(
						player, figure.getWorldLocation()) <= CitizenChatter.DEFAULT_RADIUS_TILES)
					{
						near.add(figure);
						if (!hagglers.contains(figure.getUuid()))
						{
							calls.put(figure.getName(), 0);
						}
					}
				}
				Set<UUID> up = new HashSet<>();
				Set<UUID> heard = new HashSet<>();
				long shown = 0;
				int most = 0;
				int ticks = 3000;
				for (int tick = 0; tick < ticks; tick++)
				{
					shippedScene.onGameTick(player, shippedView);
					int now = 0;
					for (EntityDefinition figure : near)
					{
						CitizenRemarks remarks = shippedScene.wrapperFor(figure).getRemarks();
						boolean calling = remarks.isTalking() && !remarks.isScripted();
						now += calling ? 1 : 0;
						if (remarks.isTalking())
						{
							heard.add(figure.getUuid());
						}
						if (!calling)
						{
							up.remove(figure.getUuid());
						}
						else if (up.add(figure.getUuid()) && !hagglers.contains(figure.getUuid()))
						{
							calls.merge(figure.getName(), 1, Integer::sum);
						}
					}
					shown += now;
					most = Math.max(most, now);
				}
				String at = regionId + " at " + Arrays.toString(dial) + ": " + calls;
				double average = shown / (double) ticks;
				assertTrue("a crowd to ask about, " + at, calls.size() >= 8);
				assertEquals("everybody is heard, " + at, near.size(), heard.size());
				assertTrue("the calls keep to their own limit, " + at + most,
					most <= CitizenChatter.MARKET_MAX_CONCURRENT);
				assertTrue("nobody hogs it, " + at,
					Collections.max(calls.values()) <= 2 * Collections.min(calls.values()));
				assertTrue("and the market is as loud as it was asked to be, " + average + " in " + at,
					dial[0] > CitizenChatter.DEFAULT_ROLL_INTERVAL_TICKS ? average < 2 : average > 4);
			}
		}
	}

	/** "Chance every" quiets a market with everything else. */
	@Test
	public void theMarketsCadenceFollowsTheDial()
	{
		int normal = CitizenChatter.DEFAULT_ROLL_INTERVAL_TICKS;
		assertEquals(20, CitizenChatter.marketIntervalTicks(normal));
		assertEquals(40, CitizenChatter.marketIntervalTicks(2 * normal));
		assertEquals(CitizenChatter.MIN_ROLL_INTERVAL_TICKS, CitizenChatter.marketIntervalTicks(1));
	}

	/** Alone in the street a seller has every slot to itself, so the dial is all that paces it. */
	@Test
	public void aSellerSlowsDownWithTheDialAndPausesBetweenCalls()
	{
		int quick = callsOfALoneSeller(CitizenChatter.DEFAULT_ROLL_INTERVAL_TICKS);
		int slow = callsOfALoneSeller(4 * CitizenChatter.DEFAULT_ROLL_INTERVAL_TICKS);
		assertTrue("four times slower is about a quarter of the calls: " + quick + " then " + slow,
			slow > 0 && slow * 3 < quick);
	}

	private int callsOfALoneSeller(int interval)
	{
		EntityDefinition seller = seller(3221, 3421, "Sparse", "Selling lobs");
		scene = new EntityScene(client, regions, config, config.overrides());
		config.setNostalgiaScenes(true).setRemarkIntervalTicks(interval);
		config.setRemarkDwellTicks(CitizenChatter.MAX_DWELL_TICKS);
		spawn(seller);
		CitizenRemarks remarks = scene.wrapperFor(seller).getRemarks();
		int calls = 0;
		int up = 0;
		for (int tick = 0; tick < 2000; tick++)
		{
			scene.onGameTick(PLAYER, view);
			boolean talking = remarks.isTalking();
			calls += talking && up == 0 ? 1 : 0;
			up = talking ? up + 1 : 0;
			assertTrue("a line has to end before the next", up < CitizenChatter.marketIntervalTicks(interval));
		}
		return calls;
	}

	/** A seller that had to wait for a slot does not start again on the tick its line ends. */
	@Test
	public void aWaitingSellerStillPauses()
	{
		CitizenRemarks remarks = CitizenRemarks.forDefinition(seller(3221, 3421, "Sparse", "Selling lobs"));
		remarks.await();
		assertTrue("nothing said yet", remarks.hasPaused(1));
		remarks.say(10, 9);
		assertFalse("its turn is used", remarks.isWaiting());
		remarks.expire(19);
		assertFalse(remarks.isTalking());
		assertFalse("ended this tick", remarks.hasPaused(19));
		assertTrue(remarks.hasPaused(20));
		remarks.await();
		remarks.clear();
		assertFalse("a seller that left the screen is not still queueing", remarks.isWaiting());
		assertTrue("the clock may have gone back to 0", remarks.hasPaused(1));
		assertEquals(0, remarks.calledAt());
	}

	/** The same through the chatter pass, for a seller that always wants the next slot. */
	@Test
	public void anEagerSellerStillLeavesAGap()
	{
		EntityDefinition seller = seller(3221, 3421, "Sparse", "Selling lobs");
		config.setNostalgiaScenes(true).setRemarkDwellTicks(CitizenChatter.MAX_DWELL_TICKS);
		spawn(seller);
		CitizenRemarks remarks = scene.wrapperFor(seller).getRemarks();
		int up = 0;
		int calls = 0;
		for (int tick = 0; tick < 500; tick++)
		{
			remarks.await();
			scene.onGameTick(PLAYER, view);
			calls += remarks.isTalking() && up == 0 ? 1 : 0;
			up = remarks.isTalking() ? up + 1 : 0;
			assertTrue("silent for a tick between lines", up < CitizenChatter.MARKET_INTERVAL_TICKS);
		}
		assertTrue("it called again and again: " + calls, calls > 10);
	}

	/** The market's haggles leave the street its budget. */
	@Test
	public void aHaggleDoesNotUseTheStreetsBudget()
	{
		EntityDefinition first = seller(3221, 3421, "Sparse", "Selling lobs");
		EntityDefinition second = seller(3223, 3421, "Sparse", "Buying lobs");
		EntityDefinition citizen = regions.talker(VARROCK, 3224, 3423, "Busy today.");
		regions.file(VARROCK, Arrays.asList(first, second, citizen), Collections.singletonList(
			FakeRegions.conversation("haggle", 3, new ConversationDefinition.Line(first.getUuid(), "200 ea."),
				new ConversationDefinition.Line(second.getUuid(), "nty."))));
		config.setNostalgiaScenes(true).setMaxConcurrentRemarks(1);
		scene.syncRegions(view);
		VisibilityPasses.settle(scene, PLAYER, view);
		boolean spoke = false;
		boolean haggled = false;
		for (int tick = 0; tick < 2000; tick++)
		{
			scene.onGameTick(PLAYER, view);
			spoke |= scene.wrapperFor(citizen).getRemarks().isTalking();
			haggled |= scene.wrapperFor(second).getRemarks().isScripted();
		}
		assertTrue("the haggle ran", haggled);
		assertTrue("and the citizen got a word in", spoke);
	}

	/** The street still goes nearest first: only the market takes turns. */
	@Test
	public void theStreetsBudgetGoesToTheNearestCitizen()
	{
		// Twelve whose turn falls on the same tick, one tile further off each time, so every
		// round is a contest for the one slot.
		List<EntityDefinition> crowd = new ArrayList<>();
		while (crowd.size() < 12)
		{
			EntityDefinition citizen = regions.talker(VARROCK, 3221 + crowd.size(), 3421, "Busy today.");
			if (CitizenRemarks.forDefinition(citizen).dueAt(0, CitizenChatter.MIN_ROLL_INTERVAL_TICKS))
			{
				crowd.add(citizen);
			}
		}
		config.setMaxConcurrentRemarks(1).setRemarkIntervalTicks(CitizenChatter.MIN_ROLL_INTERVAL_TICKS);
		spawn(crowd.toArray(new EntityDefinition[0]));
		int near = 0;
		int far = 0;
		for (int tick = 0; tick < 5000; tick++)
		{
			scene.onGameTick(PLAYER, view);
			for (int i = 0; i < crowd.size(); i++)
			{
				if (scene.wrapperFor(crowd.get(i)).getRemarks().isTalking())
				{
					near += i < 4 ? 1 : 0;
					far += i < 4 ? 0 : 1;
				}
			}
		}
		// The nearest four take about 70% nearest first, and would take a third by lot.
		assertTrue(near + " near, " + far + " far", near > far);
	}

	// --- bad and missing values ---------------------------------------------------------

	@Test
	public void aBadEffectColourOrRecolourCostsOnlyItself()
	{
		EntityRecord record = regions.marketRecord(3221, 3421, "Sparse", "Selling lobs");
		record.chatEffect = "wobble";
		record.chatColour = "mauve";
		MergedObjectRecord hat = new MergedObjectRecord();
		hat.objectId = 187;
		hat.recolorFind = new int[]{926, 927};
		hat.recolorReplace = new int[]{43968};
		record.mergedObjects = Collections.singletonList(hat);
		EntityDefinition seller = regions.market(VARROCK, record);
		assertEquals("an unknown effect stands still", ChatterEffect.NONE, seller.getChatEffect());
		assertNull("an unknown colour is no colour", seller.getMarketColour());

		config.setNostalgiaScenes(true);
		spawn(seller);
		assertTrue("the seller still stands there", active(seller));
		assertTrue("in an unpainted hat", client.lastLoaded(187).calls().isEmpty());
	}

	/** A buyer walks, so its authored tile is not where it stands and is not asked about. */
	@Test
	public void aBuyersOwnTileIsNotHeldToTheGroundCheck()
	{
		int buyers = 0;
		for (EntityDefinition figure : shipped(12597).getEntities())
		{
			if (!figure.isNostalgia() || figure.getRoute() == null)
			{
				continue;
			}
			buyers++;
			FakeClient shippedClient = new FakeClient().withShippedNpcAppearances();
			FakeRegions files = new FakeRegions();
			files.file(12597, figure);
			config.setNostalgiaScenes(true).setCrowdDensity(CrowdDensity.CROWDED);
			EntityScene street = new EntityScene(shippedClient, files, config, config.overrides());
			FakeWorldView ground = FakeWorldView.around(figure.getWorldLocation(), 12597);
			ground.block(figure.getWorldLocation());
			street.syncRegions(ground);
			VisibilityPasses.settle(street, figure.getWorldLocation(), ground);
			assertTrue(figure.label(), street.wrapperFor(figure).isActive());
		}
		assertEquals(2, buyers);
	}

	// --- how a line is drawn -----------------------------------------------------------

	@Test
	public void colourIsOffUntilAskedForAndTheMarkerComesWithIt()
	{
		RecordingOverlay overlay = overlay("", "red");
		overlay.frame(0);
		assertEquals("the plugin's own colour, and no marker needed",
			Collections.singletonList("Selling lobs " + CitizenLabel.FAKE_COLOUR), overlay.drawn);

		config.setMarketColours(true);
		overlay.frame(1);
		assertEquals("with the colour on, the magenta marker is what says it is not a player",
			Arrays.asList("Selling lobs " + Color.RED,
				ChatterOverlay.MARKER + " " + CitizenLabel.FAKE_COLOUR), overlay.drawn);
	}

	@Test
	public void waveMovesTheLettersAndNotTheMarker()
	{
		config.setMarketColours(true);
		RecordingOverlay overlay = overlay("wave", "red");
		Set<Integer> letterHeights = new HashSet<>();
		Set<Integer> markerHeights = new HashSet<>();
		for (int cycle = 0; cycle < 40; cycle++)
		{
			overlay.frame(cycle);
			int last = overlay.drawnAt.size() - 1;
			assertEquals("a letter at a time, then the marker", "Selling lobs".length(), last);
			assertEquals("each letter in its place", 100 + overlay.graphics.getFontMetrics()
				.stringWidth("Selling lob"), overlay.drawnAt.get(last - 1).getX(), 1);
			letterHeights.add(overlay.drawnAt.get(0).getY());
			markerHeights.add(overlay.drawnAt.get(last).getY());
		}
		assertTrue("the first letter rides the wave: " + letterHeights, letterHeights.size() > 5);
		assertEquals(Collections.singleton(200), markerHeights);
	}

	@Test
	public void scrollAndSlideStayInTheirWindowAndGiveTheClipBack()
	{
		for (String effect : new String[]{"scroll", "slide"})
		{
			RecordingOverlay overlay = overlay(effect, null);
			Shape before = overlay.graphics.getClip();
			overlay.frame(0);
			assertNotNull(effect + " has to be clipped while it is drawn", overlay.clips.get(0));
			assertEquals(effect + " has to leave the clip as it found it", before,
				overlay.graphics.getClip());
			int first = effect.equals("scroll") ? overlay.drawnAt.get(0).getX()
				: overlay.drawnAt.get(0).getY();
			overlay.frame(10);
			int then = effect.equals("scroll") ? overlay.drawnAt.get(0).getX()
				: overlay.drawnAt.get(0).getY();
			assertTrue(effect + " moves: " + first + " then " + then, first != then);
		}
	}

	/** Yellow is not the plugin's magenta either, so every kind of market line keeps the marker. */
	@Test
	public void aYellowLineHasTheMarkerWhateverItsEffect()
	{
		config.setChatterColour(ChatterColour.YELLOW);
		for (String effect : new String[]{"", "wave", "wave2", "shake", "scroll", "slide"})
		{
			RecordingOverlay overlay = overlay(effect, null);
			overlay.frame(0);
			assertEquals("'" + effect + "'", ChatterOverlay.MARKER + " " + CitizenLabel.FAKE_COLOUR,
				overlay.drawn.get(overlay.drawn.size() - 1));
		}
	}

	@Test
	public void theClipIsTheTextsOwnWindow()
	{
		int text = overlay("slide", null).graphics.getFontMetrics().stringWidth("Selling lobs");
		RecordingOverlay slide = overlay("slide", null);
		slide.frame(0);
		assertEquals(text + 1, slide.clips.get(0).getBounds().width);
		RecordingOverlay scroll = overlay("scroll", null);
		scroll.frame(0);
		assertEquals(2 * ChatterEffect.SCROLL_HALF_WIDTH + 1, scroll.clips.get(0).getBounds().width);
	}

	/** Text arrives and leaves within the line's own time, and does it again for the next line. */
	@Test
	public void movingTextIsTimedByItsOwnLine()
	{
		RecordingOverlay overlay = overlay("scroll", null);
		int dwell = overlay.remarks.dwellCycles();
		assertEquals("9 ticks of 30 cycles", 270, dwell);
		overlay.frame(1000);
		int start = overlay.drawnAt.get(0).getX();
		overlay.frame(1000 + dwell / 2);
		int middle = overlay.drawnAt.get(0).getX();
		overlay.frame(1000 + dwell);
		int end = overlay.drawnAt.get(0).getX();
		assertTrue(start + " " + middle + " " + end, start > middle && middle > end);

		overlay.remarks.say(20, 9);
		overlay.frame(5000);
		assertEquals("the next line starts from the edge again", start, overlay.drawnAt.get(0).getX());

		assertEquals(0, ChatterEffect.progress(0, dwell));
		assertEquals(ChatterEffect.SPAN / 2, ChatterEffect.progress(dwell / 2, dwell));
		assertEquals(ChatterEffect.SPAN, ChatterEffect.progress(10 * dwell, dwell));
		assertEquals("a slide comes in from above", -25, ChatterEffect.slideY(0));
		assertEquals("rests", 0, ChatterEffect.slideY(ChatterEffect.SPAN / 2));
		assertEquals("and leaves below", 25, ChatterEffect.slideY(ChatterEffect.SPAN));
	}

	@Test
	public void aShakeDiesAway()
	{
		int early = 0;
		int late = 0;
		for (int cycle = 0; cycle < 50; cycle++)
		{
			early = Math.max(early, Math.abs(ChatterEffect.SHAKE.characterY(3, cycle, 0)));
			late = Math.max(late, Math.abs(ChatterEffect.SHAKE.characterY(3, cycle, 56)));
		}
		assertTrue("it shakes: " + early, early >= 5);
		assertEquals("and has stopped in about a second", 0, late);
	}

	/** No colour flashes three times a second or more, and a glow ends on its last colour. */
	@Test
	public void coloursFlashSlowlyAndGlowsRunTheirCourse()
	{
		for (MarketColour colour : new MarketColour[]{MarketColour.FLASH1, MarketColour.FLASH2, MarketColour.FLASH3})
		{
			int changes = 0;
			for (int cycle = 1; cycle <= 500; cycle++)
			{
				changes += colour.at(cycle, 0).equals(colour.at(cycle - 1, 0)) ? 0 : 1;
			}
			assertTrue(colour + " changes " + changes + " times in ten seconds",
				changes > 0 && changes < 2 * 3 * 10);
		}
		assertEquals(Color.RED, MarketColour.GLOW1.at(0, 0));
		assertEquals(Color.YELLOW, MarketColour.GLOW1.at(0, ChatterEffect.SPAN / 3));
		assertEquals(Color.CYAN, MarketColour.GLOW1.at(0, ChatterEffect.SPAN));
	}

	/** A haggle is a scripted line: it stands still in the ordinary colour so it can be read. */
	@Test
	public void aHaggleIsDrawnPlain()
	{
		config.setMarketColours(true);
		RecordingOverlay overlay = overlay("wave", "red");
		overlay.remarks.sayLine("nty.", 0, 9);
		overlay.frame(0);
		assertEquals(Collections.singletonList("nty. " + CitizenLabel.FAKE_COLOUR), overlay.drawn);
	}

	// --- the panel ------------------------------------------------------------------------

	@Test
	public void theCardCountsTheMarketOnlyWhileItIsOn()
	{
		CitizenDirectory directory = new CitizenDirectory(new RegionDataLoader(TestGson.injected()));
		for (boolean on : new boolean[]{false, true})
		{
			config.setNostalgiaScenes(on);
			for (PanelModel.CityRow row : PanelModel.loggedOut(config, Collections.emptySet(),
				Collections.emptySet(), directory).getCities())
			{
				int market = directory.nostalgiaCount(row.getCity());
				assertEquals(row.getCity() != City.ARDOUGNE && row.getCity() != City.GRAND_EXCHANGE,
					row.hasNostalgia());
				assertEquals(on, row.isNostalgiaEnabled());
				assertEquals(row.getCity().getLabel(),
					directory.citizenCount(row.getCity()) + (on ? market : 0), row.getCitizens());
			}
		}
	}

	// --- the shipped records ------------------------------------------------------------------

	private static final Pattern EXAMINE = Pattern.compile("(?s).+ Not a real player\\.");
	private static final Pattern PRICE = Pattern.compile("\\d(?:\\.\\d+)?[km]\\b|\\d+ ea\\b");

	@Test
	public void everyShippedFigureKeepsTheMarketsRules()
	{
		Map<City, Map<CrowdDensity, Integer>> sellers = new EnumMap<>(City.class);
		Map<City, Integer> buyers = new EnumMap<>(City.class);
		List<String> problems = new ArrayList<>();
		int moving = 0;
		int coloured = 0;
		int silent = 0;

		for (int regionId : ShippedRegions.ids())
		{
			Set<String> names = new TreeSet<>();
			for (EntityDefinition figure : shipped(regionId).getEntities())
			{
				String label = figure.label() + " in " + regionId + ".json";
				if (figure.getUuid().toString().startsWith("add5") != figure.isNostalgia())
				{
					problems.add(label + ": the add5 marker and nostalgiaDensity go together");
				}
				if (!figure.isNostalgia())
				{
					continue;
				}

				City city = City.of(regionId);
				boolean buyer = figure.getType() == EntityType.StrollingCitizen;
				if (buyer)
				{
					buyers.merge(city, 1, Integer::sum);
				}
				else
				{
					sellers.computeIfAbsent(city, c -> new EnumMap<>(CrowdDensity.class))
						.merge(figure.getNostalgiaDensity(), 1, Integer::sum);
				}

				if (!names.add(figure.getName()))
				{
					problems.add(label + ": the name is used twice in the file");
				}
				if (!figure.getName().matches("[A-Z][a-z]+(?:[ -][a-z0-9]+)*"))
				{
					problems.add(label + ": a trade and not a player's name");
				}
				if (!EXAMINE.matcher(figure.getExamineText()).matches())
				{
					problems.add(label + ": Examine has to say it is not a real player");
				}
				if (!figure.isNoEcho() || figure.isCameo())
				{
					problems.add(label + ": noEcho, and never a cameo");
				}
				if (figure.getRemarks().length < 1)
				{
					silent++;
					if (figure.getName().matches(".*(seller|buyer|swapper|trader)"))
					{
						problems.add(label + ": a seller has something to say");
					}
				}
				boolean priced = false;
				for (String line : figure.getRemarks())
				{
					priced |= PRICE.matcher(line).find();
					if (line.length() > 40)
					{
						problems.add(label + ": too long to call out: " + line);
					}
					if (line.toLowerCase().matches(".*(doubl|trust|dice|gambl|free stuff|follow me|password|\\.com).*"))
					{
						problems.add(label + ": reads like a scam: " + line);
					}
				}
				if (priced && !buyer && !figure.getExamineText().contains("2007"))
				{
					problems.add(label + ": calls a price and Examine does not date one");
				}
				moving += figure.getChatEffect() != ChatterEffect.NONE ? 1 : 0;
				coloured += figure.getMarketColour() != null ? 1 : 0;
			}
		}

		assertEquals(Collections.emptyList(), problems);
		// Standing figures by the lowest density that shows them. Falador was 16, 18, 12 and 12
		// until the Party Room; the six cities after Varrock had none until 2026-12-30.
		Map<City, String> tiers = new EnumMap<>(City.class);
		tiers.put(City.FALADOR, "{Crowded=19, Full=22, Normal=15, Sparse=16}");
		tiers.put(City.VARROCK, "{Crowded=7, Full=10, Normal=4, Sparse=6}");
		tiers.put(City.AL_KHARID, "{Crowded=3, Full=4, Normal=2, Sparse=3}");
		tiers.put(City.CATHERBY, "{Crowded=3, Full=4, Normal=2, Sparse=4}");
		tiers.put(City.DRAYNOR, "{Crowded=2, Full=3, Normal=3, Sparse=4}");
		tiers.put(City.EDGEVILLE, "{Crowded=3, Full=4, Normal=3, Sparse=4}");
		tiers.put(City.LUMBRIDGE, "{Crowded=2, Full=3, Normal=3, Sparse=4}");
		tiers.put(City.SEERS_VILLAGE, "{Crowded=4, Full=4, Normal=4, Sparse=4}");
		assertEquals(tiers.toString(), sellers.toString());
		assertEquals("who walks where", "{Al Kharid=2, Catherby=1, Falador=2, Varrock=2}",
			buyers.toString());
		assertEquals("figures who stand in a scene and say nothing", 54, silent);
		assertTrue("some lines move and most do not: " + moving, moving >= 20 && moving <= 38);
		assertTrue("some have a colour: " + coloured, coloured >= 20 && coloured <= 44);
	}

	/**
	 * Two sellers of different tiers in one haggle would leave one of them answering
	 * nobody at the levels between.
	 */
	@Test
	public void bothHalvesOfAHaggleAreTheSameTierAndCloseTogether()
	{
		int haggles = 0;
		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = shipped(regionId);
			Map<UUID, EntityDefinition> byUuid = new HashMap<>();
			for (EntityDefinition figure : region.getEntities())
			{
				byUuid.put(figure.getUuid(), figure);
			}
			for (ConversationDefinition haggle : region.getConversations())
			{
				EntityDefinition first = byUuid.get(haggle.getLines().get(0).getSpeaker());
				boolean market = first.isNostalgia();
				haggles += market ? 1 : 0;
				for (ConversationDefinition.Line line : haggle.getLines())
				{
					EntityDefinition speaker = byUuid.get(line.getSpeaker());
					assertEquals(haggle.getId() + " mixes the market with the street", market,
						speaker.isNostalgia());
					assertEquals(haggle.getId(), first.getNostalgiaDensity(), speaker.getNostalgiaDensity());
					if (market)
					{
						assertTrue(haggle.getId() + " is shouted across the market",
							RenderPolicy.tileDistance(first.getWorldLocation(), speaker.getWorldLocation()) <= 10);
					}
				}
			}
		}
		assertEquals("three in each market, then Edgeville, the cow field and Seers' Village", 9, haggles);
	}

	/** Nobody shares a tile with anybody, or stands where a buyer or a couple walks. */
	@Test
	public void noSellerStandsOnAnybodyOrInAWalkersWay()
	{
		Map<WorldPoint, String> taken = new HashMap<>();
		List<EntityDefinition> sellers = new ArrayList<>();
		Set<WorldPoint> walked = new HashSet<>();
		for (int regionId : ShippedRegions.ids())
		{
			for (EntityDefinition figure : shipped(regionId).getEntities())
			{
				if (figure.getRoute() != null)
				{
					for (int tick = 0; tick < figure.getRoute().length(); tick++)
					{
						walked.add(figure.getRoute().tileAt(tick));
					}
				}
				else if (figure.isNostalgia())
				{
					sellers.add(figure);
				}
				else
				{
					taken.put(figure.getWorldLocation(), figure.label());
				}
			}
		}
		// 85 sellers until the seven other scenes of 2026-12-30.
		assertEquals(178, sellers.size());
		assertTrue("the routes were walked", walked.size() > 300);
		for (EntityDefinition seller : sellers)
		{
			assertNull(seller.label() + " shares a tile",
				taken.put(seller.getWorldLocation(), seller.label()));
			assertFalse(seller.label() + " is in a walker's way", walked.contains(seller.getWorldLocation()));
		}
	}

	// --- helpers --------------------------------------------------------------------------------

	private static RegionDefinition shipped(int regionId)
	{
		RegionDefinition region = new RegionDataLoader(TestGson.injected()).loadRegion(regionId);
		assertNotNull("region " + regionId + " failed to load", region);
		return region;
	}

	private EntityDefinition seller(int x, int y, String density, String... remarks)
	{
		return regions.market(VARROCK, regions.marketRecord(x, y, density, remarks));
	}

	private void spawn(EntityDefinition... entities)
	{
		regions.file(VARROCK, entities);
		scene.syncRegions(view);
		VisibilityPasses.settle(scene, PLAYER, view);
	}

	private boolean active(EntityDefinition definition)
	{
		return scene.wrapperFor(definition).isActive();
	}

	private RecordingOverlay overlay(String effect, @Nullable String colour)
	{
		EntityRecord record = regions.marketRecord(3221, 3421, "Sparse", "Selling lobs");
		record.chatEffect = effect.isEmpty() ? null : effect;
		record.chatColour = colour;
		EntityDefinition seller = regions.market(VARROCK, record);
		scene = new EntityScene(client, regions, config, config.overrides());
		config.setNostalgiaScenes(true);
		spawn(seller);
		CitizenRemarks remarks = scene.wrapperFor(seller).getRemarks();
		remarks.say(0, 9);
		return new RecordingOverlay(remarks);
	}

	private final class RecordingOverlay extends ChatterOverlay
	{
		private final Graphics2D graphics =
			new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB).createGraphics();
		private final CitizenRemarks remarks;
		private final List<String> drawn = new ArrayList<>();
		private final List<Point> drawnAt = new ArrayList<>();
		private final List<Shape> clips = new ArrayList<>();

		private RecordingOverlay(CitizenRemarks remarks)
		{
			super(null, client, scene, config);
			this.remarks = remarks;
		}

		private void frame(int cycle)
		{
			drawn.clear();
			drawnAt.clear();
			clips.clear();
			client.setGameCycle(cycle);
			render(graphics);
		}

		@Override
		Point textLocation(Graphics2D graphics, LocalPoint at, String text)
		{
			return new Point(100, 200);
		}

		@Override
		void drawText(Graphics2D graphics, Point at, String text, Color colour)
		{
			drawn.add(text + " " + colour);
			drawnAt.add(at);
			clips.add(graphics.getClip());
		}
	}
}
