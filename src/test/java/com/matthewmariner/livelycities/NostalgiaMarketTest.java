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
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.runelite.api.Point;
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
 * <p>Mutations run on 2026-12-28, each red here: the {@code marketsAllowed} gate removed or
 * the setting defaulting to on, {@code CrowdDensity.reaches} flipped or skipped, an unknown
 * density read as Sparse, a market source allowed to seed echoes, the seller's ground check
 * removed, {@code cloneColors} or the recolour dropped from a merged part, the market filling
 * from the street's count or with no cap of its own, its cadence ignoring the dial, a colour
 * drawn without the setting, a coloured line with no marker, the clip not restored, an effect
 * on a haggle, a still wave, and "Not a real player." cut from one seller. The ground check
 * had no test until that run came back green.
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
	public void aFreshInstallShowsNoMarket()
	{
		EntityDefinition seller = seller(3221, 3421, "Sparse");
		EntityDefinition citizen = regions.citizen(VARROCK, 3223, 3421, 0);
		spawn(seller, citizen);

		assertFalse("off unless the player ticks it", active(seller));
		assertTrue("and the townsfolk are not part of it", active(citizen));

		config.setNostalgiaMarkets(true);
		scene.onSettingsChanged(PLAYER, view);
		assertTrue("on the click", active(seller));

		config.setNostalgiaMarkets(false);
		scene.onSettingsChanged(PLAYER, view);
		assertFalse("and off on the click", active(seller));
	}

	@Test
	public void theMarketNeedsItsCityToo()
	{
		EntityDefinition seller = seller(3221, 3421, "Sparse");
		config.setNostalgiaMarkets(true).disableOnly(City.VARROCK);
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
		config.setNostalgiaMarkets(true);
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
		config.setNostalgiaMarkets(true);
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
		assertTrue(seller.isMarket());
		assertEquals(CrowdDensity.CROWDED, seller.getMarketDensity());
		assertFalse("and a record without the field is not one",
			regions.citizen(VARROCK, 3223, 3421, 0).isMarket());
	}

	@Test
	public void aSellerSeedsNoEcho()
	{
		EntityRecord record = regions.marketRecord(3221, 3421, "Sparse");
		record.modelRecolorFind = new int[]{8741, 25238, 4626};
		record.modelRecolorReplace = new int[]{100, 200, 300};
		EntityDefinition seller = regions.market(VARROCK, record);
		record.marketDensity = null;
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
		config.setNostalgiaMarkets(true);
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
		config.setNostalgiaMarkets(true).setMaxConcurrentRemarks(1);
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

	/** "Chance every" quiets a market with everything else, and a line always leaves a gap. */
	@Test
	public void theMarketsCadenceFollowsTheDial()
	{
		int normal = CitizenChatter.DEFAULT_ROLL_INTERVAL_TICKS;
		assertEquals(20, CitizenChatter.marketIntervalTicks(normal));
		assertEquals(40, CitizenChatter.marketIntervalTicks(2 * normal));
		assertEquals(CitizenChatter.MIN_ROLL_INTERVAL_TICKS, CitizenChatter.marketIntervalTicks(1));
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
			config.setNostalgiaMarkets(on);
			for (PanelModel.CityRow row : PanelModel.loggedOut(config, Collections.emptySet(),
				Collections.emptySet(), directory).getCities())
			{
				int market = directory.marketCount(row.getCity());
				assertEquals(row.getCity() == City.FALADOR || row.getCity() == City.VARROCK,
					row.hasMarket());
				assertEquals(on, row.isMarketEnabled());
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

		for (int regionId : ShippedRegions.ids())
		{
			Set<String> names = new TreeSet<>();
			for (EntityDefinition figure : shipped(regionId).getEntities())
			{
				String label = figure.label() + " in " + regionId + ".json";
				if (figure.getUuid().toString().startsWith("add5") != figure.isMarket())
				{
					problems.add(label + ": the add5 marker and marketDensity go together");
				}
				if (!figure.isMarket())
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
						.merge(figure.getMarketDensity(), 1, Integer::sum);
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
					problems.add(label + ": a seller has something to say");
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
		assertEquals("Falador's sellers by tier, densest first", "{Crowded=16, Full=18, Normal=12, Sparse=12}",
			String.valueOf(sellers.get(City.FALADOR)));
		assertEquals("Varrock's", "{Crowded=7, Full=10, Normal=4, Sparse=6}",
			String.valueOf(sellers.get(City.VARROCK)));
		assertEquals("two buyers walk each", "{Falador=2, Varrock=2}", buyers.toString());
		assertTrue("some lines move and most do not: " + moving, moving >= 20 && moving <= 35);
		assertTrue("some have a colour: " + coloured, coloured >= 20 && coloured <= 40);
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
				boolean market = first.isMarket();
				haggles += market ? 1 : 0;
				for (ConversationDefinition.Line line : haggle.getLines())
				{
					EntityDefinition speaker = byUuid.get(line.getSpeaker());
					assertEquals(haggle.getId() + " mixes the market with the street", market,
						speaker.isMarket());
					assertEquals(haggle.getId(), first.getMarketDensity(), speaker.getMarketDensity());
					if (market)
					{
						assertTrue(haggle.getId() + " is shouted across the market",
							RenderPolicy.tileDistance(first.getWorldLocation(), speaker.getWorldLocation()) <= 10);
					}
				}
			}
		}
		assertEquals("three in each market", 6, haggles);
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
				else if (figure.isMarket())
				{
					sellers.add(figure);
				}
				else
				{
					taken.put(figure.getWorldLocation(), figure.label());
				}
			}
		}
		assertEquals(85, sellers.size());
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
		config.setNostalgiaMarkets(true);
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
