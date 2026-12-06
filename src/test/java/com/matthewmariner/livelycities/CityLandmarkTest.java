package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * <b>Every city has somebody standing at its centre.</b> For each of the nine cities, one
 * or more landmark tiles a player would call the middle of it, each of which has to be in
 * a region that city claims, in a region a data file ships for, and within the default
 * render distance of at least one citizen shipped under that city.
 *
 * <h2>What went wrong</h2>
 *
 * <p>GitHub issue #8, "Ardougne: nothing renders in the city centre". {@link City#ARDOUGNE}
 * claimed the monastery (10290), a strip north of the city (10548) and the Legends' Guild
 * path (10804), and every one of those had figures in it, so every test here was green.
 * East Ardougne's market square is region 10547, and nothing claimed it or shipped for it:
 * a player standing in the square saw nobody. {@link CityTest} checks that every file has a
 * city and every city's regions have a file, which is a claim about the files and not
 * about the places. This is the claim about the places.
 *
 * <h2>Choosing a landmark</h2>
 *
 * <p>A landmark is a tile the game puts at a city's centre: a square, a bank, a palace, a
 * well. Each was put through {@link RenderPolicy#regionIdOf} and has to land in a region
 * that already ships; Draynor's own map centre falls in 12339, which nothing claims, so
 * its landmarks are the bank and the market, where the village's figures are. A landmark
 * that does not land in a shipped region is either a mistake in the table or a real gap,
 * and a real gap goes in {@link #KNOWN_GAPS} with the reason it is still open.
 *
 * <h2>Mutations, 2026-12-05</h2>
 *
 * <ul>
 *   <li>Taking 10547 back out of {@link City#ARDOUGNE} turns
 *       {@link #everyCityHasSomebodyAtItsLandmarks} red, naming the market square as
 *       claimed by no city.</li>
 *   <li>Renaming {@code 10547.json} out of the resources (the claim left in place) turns it
 *       red as a region with no file; {@link CityTest} goes red too, from the other
 *       side.</li>
 *   <li>Moving the Ardougne market landmark to the castle's tile turns it red three ways
 *       at once: unclaimed, unshipped and nobody within reach.</li>
 *   <li>Deleting the castle from {@link #KNOWN_GAPS} and adding it to {@link #LANDMARKS}
 *       turns it red, which is what the second Ardougne pass has to fix; leaving it in
 *       both turns {@link #aKnownGapIsStillAGapAndSaysWhy} red.</li>
 * </ul>
 *
 * <p>Each rule is also broken one at a time against a fixture in
 * {@link #theCheckCatchesEachWayALandmarkCanBeEmpty}.
 */
public class CityLandmarkTest
{
	/**
	 * How far from a landmark the nearest of its city's citizens may stand: the cull radius
	 * a fresh install gets, so a player on the landmark tile with the settings untouched
	 * has somebody drawn. Chebyshev, as the cull is.
	 */
	private static final int REACH = RenderPolicy.DEFAULT_CULL_RADIUS;

	/**
	 * The landmarks, at least one per city. The coordinates are the OSRS Wiki's map
	 * coordinates for each place, or the tile beside it where the place itself is a
	 * building or a 2x2 object.
	 */
	private static final List<Landmark> LANDMARKS = Collections.unmodifiableList(Arrays.asList(
		new Landmark(City.AL_KHARID, "the well on the main road", 3293, 3183),
		new Landmark(City.AL_KHARID, "the palace gate", 3293, 3167),
		new Landmark(City.ARDOUGNE, "the market square", 2662, 3307),
		new Landmark(City.ARDOUGNE, "the monastery", 2606, 3215),
		new Landmark(City.CATHERBY, "the bank", 2809, 3440),
		new Landmark(City.CATHERBY, "the beach outside the fishing shop", 2833, 3442),
		new Landmark(City.DRAYNOR, "the bank", 3092, 3245),
		new Landmark(City.DRAYNOR, "the market", 3082, 3250),
		new Landmark(City.EDGEVILLE, "the bank", 3094, 3492),
		new Landmark(City.FALADOR, "the square by the statue", 2965, 3382),
		new Landmark(City.FALADOR, "the park", 2995, 3375),
		new Landmark(City.GRAND_EXCHANGE, "the Exchange floor", 3165, 3487),
		new Landmark(City.LUMBRIDGE, "the castle courtyard", 3222, 3218),
		new Landmark(City.VARROCK, "the square by the fountain", 3212, 3428)));

	/**
	 * Landmarks that are known not to pass yet, each with the reason. A gap here is a work
	 * item, and {@link #aKnownGapIsStillAGapAndSaysWhy} makes sure it is removed from this
	 * list the day it is fixed rather than left as a standing excuse.
	 */
	private static final List<KnownGap> KNOWN_GAPS = Collections.unmodifiableList(Arrays.asList(
		new KnownGap(new Landmark(City.ARDOUGNE, "the castle", 2576, 3295),
			"Ardougne's castle and zoo are region 10291, which no file covers yet. Issue #8 "
				+ "filled the market square (10547) only; the castle and the zoo are the "
				+ "second Ardougne pass.")));

	@Test
	public void everyCityHasSomebodyAtItsLandmarks()
	{
		List<String> problems = problems(LANDMARKS, claims(), shippedRegions(), shippedCitizens());
		assertEquals("landmarks with nobody at them", new ArrayList<String>(), problems);

		Set<City> covered = EnumSet.noneOf(City.class);
		for (Landmark landmark : LANDMARKS)
		{
			covered.add(landmark.city);
		}
		assertEquals("every city has to have at least one landmark, or it could empty out "
			+ "unnoticed", EnumSet.allOf(City.class), covered);
		assertEquals("landmarks checked", 14, LANDMARKS.size());
	}

	@Test
	public void aKnownGapIsStillAGapAndSaysWhy()
	{
		Map<Integer, City> claims = claims();
		Set<Integer> shipped = shippedRegions();
		List<Figure> citizens = shippedCitizens();
		for (KnownGap gap : KNOWN_GAPS)
		{
			assertTrue(gap.landmark.name + " has to say why it is allowed to be a gap",
				gap.reason.trim().length() > 20);
			assertFalse(gap.landmark.name + " is a known gap and in the landmark table at once",
				LANDMARKS.contains(gap.landmark));
			assertFalse(gap.landmark.city.name() + "'s " + gap.landmark.name + " passes now: move it "
					+ "from KNOWN_GAPS into LANDMARKS",
				problems(Collections.singletonList(gap.landmark), claims, shipped, citizens)
					.isEmpty());
		}
		assertEquals("known gaps", 1, KNOWN_GAPS.size());
		assertEquals("the castle is region 10291", 10291,
			RenderPolicy.regionIdOf(KNOWN_GAPS.get(0).landmark.x, KNOWN_GAPS.get(0).landmark.y));
	}

	/**
	 * <b>The check is proved by breaking a fixture.</b> A clean city first, then each way
	 * a landmark can be left empty, one at a time, each of which has to be reported, and
	 * nothing else.
	 */
	@Test
	public void theCheckCatchesEachWayALandmarkCanBeEmpty()
	{
		Landmark square = new Landmark(City.ARDOUGNE, "the market square", 2662, 3307);
		int region = RenderPolicy.regionIdOf(2662, 3307);
		assertEquals(10547, region);

		Map<Integer, City> claims = new HashMap<>();
		claims.put(region, City.ARDOUGNE);
		Set<Integer> shipped = new TreeSet<>(Collections.singletonList(region));
		List<Figure> figures = Collections.singletonList(
			new Figure(City.ARDOUGNE, new WorldPoint(2662 + REACH, 3307, 0)));
		List<Landmark> one = Collections.singletonList(square);

		assertEquals("a claimed, shipped landmark with a citizen at the edge of reach is fine",
			new ArrayList<String>(), problems(one, claims, shipped, figures));

		assertOneProblem("no city claims the region", one, new HashMap<>(), shipped, figures,
			"no city claims");
		Map<Integer, City> wrongCity = new HashMap<>();
		wrongCity.put(region, City.VARROCK);
		assertOneProblem("another city claims the region", one, wrongCity, shipped, figures,
			"claimed by VARROCK");
		assertOneProblem("no region file ships", one, claims, new TreeSet<>(), figures,
			"no region file");
		assertOneProblem("the nearest citizen is one tile too far", one, claims, shipped,
			Collections.singletonList(
				new Figure(City.ARDOUGNE, new WorldPoint(2662, 3307 - REACH - 1, 0))),
			"nobody of ARDOUGNE");
		assertOneProblem("the only citizen near it is another city's", one, claims, shipped,
			Collections.singletonList(new Figure(City.VARROCK, new WorldPoint(2662, 3307, 0))),
			"nobody of ARDOUGNE");
		assertOneProblem("the only citizen near it is a storey up", one, claims, shipped,
			Collections.singletonList(new Figure(City.ARDOUGNE, new WorldPoint(2662, 3307, 1))),
			"nobody of ARDOUGNE");
	}

	private static void assertOneProblem(String what, List<Landmark> landmarks,
		Map<Integer, City> claims, Set<Integer> shipped, List<Figure> figures, String expected)
	{
		List<String> problems = problems(landmarks, claims, shipped, figures);
		assertEquals(what + ": " + problems, 1, problems.size());
		assertTrue(what + ": " + problems, problems.get(0).contains(expected));
	}

	/**
	 * The rule, as a function over any landmarks, claims, files and figures, so the code
	 * that judges the shipped data can also be pointed at a fixture.
	 *
	 * @return one sentence per problem; empty if every landmark has somebody at it
	 */
	static List<String> problems(List<Landmark> landmarks, Map<Integer, City> claims,
		Set<Integer> shipped, List<Figure> figures)
	{
		List<String> problems = new ArrayList<>();
		for (Landmark landmark : landmarks)
		{
			int region = RenderPolicy.regionIdOf(landmark.x, landmark.y);
			String where = landmark.city.name() + "'s " + landmark.name + " at " + landmark.x + ","
				+ landmark.y + " (region " + region + ")";
			City claimant = claims.get(region);
			if (claimant == null)
			{
				problems.add(where + ": no city claims the region");
			}
			else if (claimant != landmark.city)
			{
				problems.add(where + ": the region is claimed by " + claimant.name());
			}
			if (!shipped.contains(region))
			{
				problems.add(where + ": there is no region file for it");
			}

			boolean somebody = false;
			for (Figure figure : figures)
			{
				WorldPoint at = figure.at;
				if (figure.city == landmark.city && at.getPlane() == 0
					&& Math.max(Math.abs(at.getX() - landmark.x), Math.abs(at.getY() - landmark.y))
					<= REACH)
				{
					somebody = true;
					break;
				}
			}
			if (!somebody)
			{
				problems.add(where + ": nobody of " + landmark.city.name() + " stands within " + REACH
					+ " tiles of it");
			}
		}
		return problems;
	}

	private static Map<Integer, City> claims()
	{
		Map<Integer, City> claims = new HashMap<>();
		for (City city : City.values())
		{
			for (int region : city.getRegionIds())
			{
				claims.put(region, city);
			}
		}
		return claims;
	}

	private static Set<Integer> shippedRegions()
	{
		return new TreeSet<>(ShippedRegions.ids());
	}

	/** Every shipped citizen, filed under the city that claims the file it ships in. */
	private static List<Figure> shippedCitizens()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		List<Figure> figures = new ArrayList<>();
		for (int region : ShippedRegions.ids())
		{
			City city = City.of(region);
			for (EntityDefinition entity : loader.loadRegion(region).getEntities())
			{
				if (city != null && entity.getType().isCitizen())
				{
					figures.add(new Figure(city, entity.getWorldLocation()));
				}
			}
		}
		assertTrue("the shipped citizens have to be on the classpath", figures.size() > 300);
		return figures;
	}

	private static final class Landmark
	{
		final City city;
		final String name;
		final int x;
		final int y;

		Landmark(City city, String name, int x, int y)
		{
			this.city = city;
			this.name = name;
			this.x = x;
			this.y = y;
		}

		@Override
		public boolean equals(Object other)
		{
			if (!(other instanceof Landmark))
			{
				return false;
			}
			Landmark that = (Landmark) other;
			return city == that.city && x == that.x && y == that.y;
		}

		@Override
		public int hashCode()
		{
			return (city.hashCode() * 31 + x) * 31 + y;
		}
	}

	private static final class KnownGap
	{
		final Landmark landmark;
		final String reason;

		KnownGap(Landmark landmark, String reason)
		{
			this.landmark = landmark;
			this.reason = reason;
		}
	}

	private static final class Figure
	{
		final City city;
		final WorldPoint at;

		Figure(City city, WorldPoint at)
		{
			this.city = city;
			this.at = at;
		}
	}
}
