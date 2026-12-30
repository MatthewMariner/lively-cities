package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.EntityRecord;
import com.matthewmariner.livelycities.data.MergedObjectRecord;
import com.matthewmariner.livelycities.data.PointRecord;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.runelite.api.coords.WorldPoint;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * A {@link RegionDataLoader} that serves region files built in memory.
 *
 * <p>The scene tests are about lifecycle, not parsing: they need ninety entities
 * in one region, or one entity six tiles the wrong side of a border, and writing
 * those as JSON fixtures would put the interesting part of each test in a
 * different file from the assertion. Definitions still come out of the real
 * {@link EntityDefinition#fromRecord} — only the bytes on disk are skipped.
 */
final class FakeRegions extends RegionDataLoader
{
	/**
	 * How far apart {@link #recolouredCrowd} puts its citizens: four tiles. See that
	 * method — it is the tightest grid in which every citizen can still seed its full
	 * complement of echoes, given that separation is judged against the whole region.
	 */
	static final int CROWD_SPACING_TILES = 4;

	private final Map<Integer, RegionDefinition> regions = new HashMap<>();
	private final List<Integer> loadCalls = new ArrayList<>();
	private int uuids;

	FakeRegions()
	{
		super(TestGson.injected(), "TestRegionData/");
	}

	@Override
	@Nullable
	public RegionDefinition loadRegion(int regionId)
	{
		loadCalls.add(regionId);
		return regions.get(regionId);
	}

	/**
	 * Files entities into {@code <fileRegionId>.json}, wherever their tiles
	 * happen to be — which is the whole point of some of these tests.
	 */
	FakeRegions file(int fileRegionId, List<EntityDefinition> entities)
	{
		regions.put(fileRegionId, new RegionDefinition(
			fileRegionId, RegionDataLoader.EXPECTED_VERSION, entities, 0));
		return this;
	}

	FakeRegions file(int fileRegionId, EntityDefinition... entities)
	{
		return file(fileRegionId, new ArrayList<>(Arrays.asList(entities)));
	}

	/**
	 * Files entities and the conversations they speak into one region file, the
	 * shape a set piece is authored in. The conversations are taken as already
	 * valid: what the loader drops is {@code ConversationDefinitionTest}'s subject,
	 * not the scene's.
	 */
	FakeRegions file(
		int fileRegionId, List<EntityDefinition> entities, List<ConversationDefinition> conversations)
	{
		regions.put(fileRegionId, new RegionDefinition(
			fileRegionId, RegionDataLoader.EXPECTED_VERSION, entities, 0, Collections.emptyMap(), conversations));
		return this;
	}

	/** A script whose lines are said in the order given, one every {@code everyTicks}. */
	static ConversationDefinition conversation(String id, int everyTicks, ConversationDefinition.Line... lines)
	{
		return new ConversationDefinition(id, everyTicks, Arrays.asList(lines));
	}

	/** One line of a script. */
	static ConversationDefinition.Line line(EntityDefinition speaker, String text)
	{
		return new ConversationDefinition.Line(speaker.getUuid(), text);
	}

	/**
	 * One citizen, filed under {@code fileRegionId}, standing on the given tile.
	 */
	EntityDefinition citizen(int fileRegionId, int x, int y, int plane, int... modelIds)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Citizen " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.worldLocation = point(x, y, plane);
		record.modelIds = modelIds.length == 0 ? new int[]{100} : modelIds;

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable definition", definition);
		return definition;
	}

	/**
	 * One citizen dressed from an NPC id rather than from raw model ids — and
	 * carrying <b>no</b> {@code modelIds} at all, which is the shape the six shipped
	 * cameos have and the shape {@code EntityDefinition}'s relaxed gate exists for.
	 *
	 * <p>Not a cameo: the appearance mechanism and the opt-in flag are separate
	 * questions (see {@code EntityRecord.npcAppearanceId}), and a fixture that
	 * bundled them would make "the cameos checkbox governs cameos, not
	 * NPC-dressed entities" untestable.
	 *
	 * <p>It carries a three-pair recolour palette for the same reason
	 * {@link #cameoWithModelIds} does: {@link CitizenEcho} refuses an NPC-dressed
	 * source because a re-dealt palette would not change how it looks (the colours
	 * come from the composition), and that refusal is only observable on a source
	 * whose palette would otherwise have been rich enough to seed two echoes.
	 */
	EntityDefinition npcDressed(int fileRegionId, int x, int y, int npcAppearanceId)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "NPC-dressed citizen " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.examineText = "Wearing somebody else's clothes.";
		record.worldLocation = point(x, y, 0);
		record.npcAppearanceId = npcAppearanceId;
		record.modelRecolorFind = new int[]{1, 2, 3};
		record.modelRecolorReplace = new int[]{101, 102, 103};

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable NPC-dressed citizen", definition);
		assertEquals("the fixture is pointless if the npcAppearanceId was dropped",
			npcAppearanceId, definition.getNpcAppearanceId());
		assertEquals("an NPC-dressed record carries no raw model ids", 0, definition.getModelIds().length);
		return definition;
	}

	/**
	 * One cameo: a named, player-shaped likeness dressed from an NPC id, which the
	 * {@code cameos} checkbox governs.
	 *
	 * <p>Carries a remark, because all six shipped cameos do and because "hide and
	 * mute work on a cameo like any citizen" needs something to mute. Carries no
	 * recolour palette, because none of the shipped six does — their colours come from
	 * the NPC composition. {@link #cameoWithModelIds} is the fixture for the one claim
	 * that needs a palette.
	 */
	EntityDefinition cameo(int fileRegionId, int x, int y, int npcAppearanceId)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Cameo " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.examineText = "A likeness, not a player.";
		record.remarks = new String[]{"Say cheese."};
		record.worldLocation = point(x, y, 0);
		record.npcAppearanceId = npcAppearanceId;
		record.cameo = true;
		record.baseOrientation = 1792;

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable cameo", definition);
		assertTrue("the fixture is pointless if the cameo flag was dropped", definition.isCameo());
		return definition;
	}

	/** A record for one market seller, for a test to change before {@link #market} reads it. */
	EntityRecord marketRecord(int x, int y, String density, String... remarks)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Seller " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.remarks = remarks;
		record.worldLocation = point(x, y, 0);
		record.modelIds = new int[]{100};
		record.nostalgiaDensity = density;
		return record;
	}

	EntityDefinition market(int fileRegionId, EntityRecord record)
	{
		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable seller", definition);
		return definition;
	}

	/**
	 * A cameo dressed the old way — raw {@code modelIds} plus a three-pair recolour
	 * palette — which is to say a cameo that would seed two {@link CitizenEcho} echoes
	 * if being a cameo were not the reason it does not.
	 *
	 * <p><b>This fixture exists to keep one guard honest.</b> No shipped cameo carries
	 * a palette, and {@link CitizenEcho} refuses an NPC-dressed source as well as a
	 * cameo one — so a fixture cameo built by {@link #cameo} is refused for two other
	 * reasons before the cameo check is even reached, and "a cameo seeds no echoes"
	 * would be indistinguishable from "this fixture has nothing to re-deal". Deleting
	 * the cameo branch from {@code echoesOfSource} has to turn a test red, and this is
	 * what makes it.
	 *
	 * <p>The shape is legal, not contrived: the {@code cameo} flag and the appearance
	 * mechanism are independent record fields, and a future cameo could perfectly well
	 * be authored from model ids.
	 */
	EntityDefinition cameoWithModelIds(int fileRegionId, int x, int y)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Cameo with a wardrobe " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.examineText = "A likeness, not a player.";
		record.remarks = new String[]{"Say cheese."};
		record.worldLocation = point(x, y, 0);
		record.modelIds = new int[]{100};
		record.cameo = true;
		record.baseOrientation = 1792;
		record.modelRecolorFind = new int[]{1, 2, 3};
		record.modelRecolorReplace = new int[]{101, 102, 103};

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable cameo", definition);
		assertTrue("the fixture is pointless if the cameo flag was dropped", definition.isCameo());
		assertEquals("and pointless if it has no palette to re-deal",
			3, definition.getRecolorFind().length);
		return definition;
	}

	/**
	 * One citizen carrying a recolour palette, which is what makes it seed
	 * {@link CitizenEcho} echoes.
	 *
	 * <p>Needed rather than an extra argument on {@link #citizen}, because "a citizen
	 * that seeds echoes" and "a citizen that seeds none" are two fixtures the crowd
	 * tests need side by side: of the 87 shipped citizens that reach
	 * {@link CitizenEcho}'s palette check, 22 have too little palette to re-deal — 20
	 * carry no recolour pairs at all and 2 carry a single pair, and the check wants two.
	 * So a fixture where everybody seeds echoes could not tell "the dial added the
	 * derived citizens" from "the dial doubled everything".
	 *
	 * <p><b>87, not the 338 non-cameo citizens.</b> The two figures are a long way apart
	 * and they are not the same population: 344 shipped citizens minus the 6 cameos is
	 * 338, and {@link CitizenEcho} turns away 251 of those 338 before the palette check
	 * is reached at all — 12 strollers, 190 records that say {@code noEcho}, 1 ("Rufus")
	 * dressed from an {@code npcAppearanceId}, and 48 whose body is sitting, miming,
	 * welded or scaled. (It was 136 and 49 when the dataset held 142 citizens, and 87 was
	 * the same 87.) Both halves of the ratio have to be the same population or the
	 * sentence is comparing two different things.
	 *
	 * <p>This paragraph read "135 … 36 … 32 … 4" until 2026-08-30, which was the count
	 * as it stood before the body rule existed. The figures it names now are the ones
	 * {@code CitizenEchoTest.everyCitizenTheDerivationRefusesIsRefusedAtExactlyOneGate}
	 * asserts, so the next time they move something goes red.
	 *
	 * <p>{@code pairs} is what decides how many echoes it seeds, and the numbers here
	 * are chosen so the relationship is visible in the fixture rather than buried:
	 * {@code find} is {@code 1..pairs} and {@code replace} is
	 * {@code 101..100+pairs}, all distinct, so every rotation of the palette is a
	 * distinct re-deal and the citizen seeds {@code min(pairs - 1,
	 * CitizenEcho.MAX_ECHOES_PER_CITIZEN)} echoes. Two pairs therefore seeds one echo
	 * and three or more seeds two.
	 */
	EntityDefinition recoloured(int fileRegionId, int x, int y, int pairs)
	{
		return recoloured(fileRegionId, x, y, 0, pairs);
	}

	/**
	 * {@link #recoloured(int, int, int, int)} on a given storey.
	 *
	 * <p>Needed rather than convenient: {@link CitizenEcho} keeps one set of claimed
	 * tiles per region and the plane is part of a tile's identity there, so "a citizen
	 * upstairs does not block a placement downstairs" is a claim that needs two
	 * storeys in one fixture to state at all.
	 */
	EntityDefinition recoloured(int fileRegionId, int x, int y, int plane, int pairs)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Recoloured citizen " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.examineText = "A citizen with a wardrobe.";
		record.worldLocation = point(x, y, plane);
		record.modelIds = new int[]{100};

		record.modelRecolorFind = new int[pairs];
		record.modelRecolorReplace = new int[pairs];
		for (int i = 0; i < pairs; i++)
		{
			record.modelRecolorFind[i] = i + 1;
			record.modelRecolorReplace[i] = 101 + i;
		}

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable recoloured citizen", definition);
		return definition;
	}

	/**
	 * One citizen that both carries a recolour palette and has something to say.
	 *
	 * <p><b>This fixture exists because of a mutation test.</b> Making
	 * {@code EntityDefinition.echoOf} hand an echo its source's {@code remarks} array
	 * instead of the empty one left the whole suite green: {@link #recoloured} has
	 * nothing to say and {@link #talker} has no palette, so no source in any fixture
	 * had both, and "an echo never speaks" was a claim no test could tell from a
	 * fixture coincidence. 24 of the 142 shipped citizens had both when this was written;
	 * 34 of the 344 do now (a remarks line and at least one recolour pair).
	 *
	 * <p>(That read "34 of the 109" until 2026-08-29, and 34 was the count of citizens
	 * carrying remarks rather than the intersection the sentence claimed — the real
	 * figure at the time was 14. The duplicate of this sentence in
	 * {@code CitizenEchoTest} was corrected in the top-up pass and this copy was not,
	 * which is the whole reason a number worth writing down twice is worth counting
	 * once: see {@code CitizenEchoTest.anEchoOfATalkativeCitizenStillHasNothingToSay}.)
	 */
	EntityDefinition recolouredTalker(int fileRegionId, int x, int y, int pairs, String... remarks)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Recoloured talker " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.examineText = "A citizen with a wardrobe and an opinion.";
		record.remarks = remarks;
		record.worldLocation = point(x, y, 0);
		record.modelIds = new int[]{100};

		record.modelRecolorFind = new int[pairs];
		record.modelRecolorReplace = new int[pairs];
		for (int i = 0; i < pairs; i++)
		{
			record.modelRecolorFind[i] = i + 1;
			record.modelRecolorReplace[i] = 101 + i;
		}

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable recoloured talker", definition);
		assertNotNull("the fixture is pointless if the remarks were dropped", definition.getRemarks());
		return definition;
	}

	/**
	 * A grid of {@link #recoloured} citizens, spaced so their echoes have somewhere
	 * to go.
	 *
	 * <p><b>{@link #CROWD_SPACING_TILES} tiles apart rather than adjacent</b>, and
	 * that number is load-bearing. An echo has to stand at least
	 * {@link CitizenEcho#MIN_SEPARATION_TILES} from <i>everything</i> the plugin
	 * renders in its region — every authored citizen and every other echo, not just
	 * its own source and sibling — so a shoulder-to-shoulder row would leave the
	 * middle of the crowd with nowhere legal to put anybody and the fixture would be
	 * testing tile contention instead of the crowd dial. Four tiles leaves the strip
	 * between two columns exactly two tiles from both of them, which is the tightest
	 * grid where every citizen in it can still seed its full
	 * {@link CitizenEcho#MAX_ECHOES_PER_CITIZEN}. Three could not: at three the whole
	 * interior of the grid is within one tile of somebody, and the tests that expect
	 * {@code 2 * count} echoes found one echo missing from the middle.
	 */
	List<EntityDefinition> recolouredCrowd(int fileRegionId, int x, int y, int count, int pairs)
	{
		List<EntityDefinition> out = new ArrayList<>(count);
		for (int i = 0; i < count; i++)
		{
			out.add(recoloured(
				fileRegionId,
				x + (i % 4) * CROWD_SPACING_TILES,
				y + (i / 4) * CROWD_SPACING_TILES,
				pairs));
		}
		return out;
	}

	/**
	 * One wandering citizen carrying a recolour palette, so it seeds echoes that
	 * stand on the authored ground of its own box.
	 */
	EntityDefinition recolouredWanderer(
		int fileRegionId, WorldPoint base, WorldPoint bl, WorldPoint tr, int pairs)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "WanderingCitizen";
		record.name = "Recoloured wanderer " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.worldLocation = point(base.getX(), base.getY(), base.getPlane());
		record.wanderBoxBL = point(bl.getX(), bl.getY(), bl.getPlane());
		record.wanderBoxTR = point(tr.getX(), tr.getY(), tr.getPlane());
		record.baseOrientation = 512;
		record.idleAnimation = "HumanIdle";
		record.moveAnimation = "HumanWalk";
		record.modelIds = new int[]{100};

		record.modelRecolorFind = new int[pairs];
		record.modelRecolorReplace = new int[pairs];
		for (int i = 0; i < pairs; i++)
		{
			record.modelRecolorFind[i] = i + 1;
			record.modelRecolorReplace[i] = 101 + i;
		}

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable recoloured wanderer", definition);
		assertNotNull("the fake's wanderer lost its box in validation", definition.getWanderBox());
		return definition;
	}

	/**
	 * One citizen that stands still but has an idle animation.
	 *
	 * <p>Needed rather than convenient: a wanderer's animation gets re-selected by
	 * {@code advanceTick} every game tick, so it could not tell "the visibility
	 * pass asked again" from "the walk asked again". A {@code StationaryCitizen}
	 * has no other clock at all, which is exactly the case a latched animation
	 * would strand for the session.
	 */
	EntityDefinition animatedCitizen(int fileRegionId, int x, int y, String idleAnimation)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Animated citizen " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.worldLocation = point(x, y, 0);
		record.idleAnimation = idleAnimation;
		record.modelIds = new int[]{100};

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable definition", definition);
		return definition;
	}

	/**
	 * One citizen with something to say.
	 *
	 * <p>Separate from {@link #citizen} rather than an extra argument to it, because
	 * "a citizen with remarks" and "a citizen with none" are two fixtures the chatter
	 * tests need side by side in the same scene: 290 of the 344 shipped citizens have
	 * nothing authored (98 of 142 when this was written), so a fixture where everybody talks would not be able to tell
	 * "the chatter skipped the silent ones" from "the chatter iterated everybody".
	 *
	 * <p>{@code examineText} is filled in as well. Every shipped citizen has one, and
	 * a fixture without it could not distinguish the Examine line's two halves.
	 */
	EntityDefinition talker(int fileRegionId, int x, int y, String... remarks)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Talker " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.examineText = "A talkative citizen.";
		record.remarks = remarks;
		record.worldLocation = point(x, y, 0);
		record.modelIds = new int[]{100};

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable talker", definition);
		return definition;
	}

	/**
	 * A row of talkers on consecutive tiles, every one saying the same thing.
	 *
	 * <p>The remark is uniform on purpose here and only here: these fixtures exist to
	 * test the <i>cap</i> and the <i>radius</i>, where what is being said is not the
	 * variable. Their tiles are not uniform, which is the axis those tests read.
	 */
	List<EntityDefinition> talkingCrowd(int fileRegionId, int x, int y, int count)
	{
		List<EntityDefinition> out = new ArrayList<>(count);
		for (int i = 0; i < count; i++)
		{
			out.add(talker(fileRegionId, x + (i % 6), y + (i / 6), "Busy today."));
		}
		return out;
	}

	/**
	 * One piece of scenery — which the dataset gives no name, examine or remarks.
	 *
	 * <p>{@code remarks} is settable anyway, so that "scenery is silenced at the
	 * validation gate" is a test about {@link EntityDefinition} rather than a test
	 * about the shipped files happening not to contain the case.
	 */
	EntityDefinition scenery(int fileRegionId, int x, int y, String... remarks)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "Scenery";
		record.uuid = String.format("00000000-0000-4000-8000-%012d", ++uuids);
		record.remarks = remarks;
		record.worldLocation = point(x, y, 0);
		record.modelIds = new int[]{100};

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built unusable scenery", definition);
		return definition;
	}

	/**
	 * One wandering citizen, filed under {@code fileRegionId}, standing on
	 * {@code base} and pacing the inclusive box {@code bl}..{@code tr}.
	 *
	 * <p>{@code baseOrientation} is a required argument rather than a default: 0
	 * is a perfectly good travel orientation (due south), so a fixture that left
	 * it at 0 could not tell "returned to its base orientation" from "never set
	 * an orientation at all".
	 */
	EntityDefinition wanderer(
		int fileRegionId,
		WorldPoint base,
		WorldPoint bl,
		WorldPoint tr,
		int baseOrientation)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "WanderingCitizen";
		record.name = "Wanderer " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.worldLocation = point(base.getX(), base.getY(), base.getPlane());
		record.wanderBoxBL = point(bl.getX(), bl.getY(), bl.getPlane());
		record.wanderBoxTR = point(tr.getX(), tr.getY(), tr.getPlane());
		record.baseOrientation = baseOrientation;
		record.idleAnimation = "HumanIdle";
		record.moveAnimation = "HumanWalk";
		record.modelIds = new int[]{100};

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable wanderer", definition);
		assertNotNull("the fake's wanderer lost its box in validation", definition.getWanderBox());
		return definition;
	}

	/**
	 * A row of citizens on consecutive tiles, so a crowd can be described in one
	 * line. Every tile stays inside the region it is filed under.
	 */
	List<EntityDefinition> crowd(int fileRegionId, int x, int y, int count, int... modelIds)
	{
		List<EntityDefinition> out = new ArrayList<>(count);
		for (int i = 0; i < count; i++)
		{
			// Six-wide rows keep the crowd inside one cull radius.
			out.add(citizen(fileRegionId, x + (i % 6), y + (i / 6), 0, modelIds));
		}
		return out;
	}

	List<Integer> loadCalls()
	{
		return loadCalls;
	}

	/**
	 * A citizen with a richly re-dealable palette whose <b>body is doing something</b>
	 * — the fixture {@link CitizenEcho#isAnOrdinaryStandingBody} exists for.
	 *
	 * <p>The palette is deliberately the same six-pair one {@link #recoloured} would
	 * give it, so that the only reason such a citizen seeds nothing is the body. A
	 * fixture that failed the palette check as well would prove nothing about the body
	 * gate at all.
	 *
	 * @param idle          an idle animation, or {@code null} for none
	 * @param scale         a scale vector, or {@code null}
	 * @param translate     a translate vector, or {@code null}
	 * @param mergedObject  an object id to weld into the body, or {@code 0} for none
	 */
	EntityDefinition recolouredButBusy(
		int fileRegionId,
		int x,
		int y,
		@Nullable LivelyAnimation idle,
		@Nullable float[] scale,
		@Nullable float[] translate,
		int mergedObject)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Busy citizen " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", uuids);
		record.examineText = "A citizen with a wardrobe and something to do.";
		record.worldLocation = point(x, y, 0);
		record.modelIds = new int[]{100};

		record.modelRecolorFind = new int[6];
		record.modelRecolorReplace = new int[6];
		for (int i = 0; i < 6; i++)
		{
			record.modelRecolorFind[i] = i + 1;
			record.modelRecolorReplace[i] = 101 + i;
		}

		record.idleAnimation = idle == null ? null : idle.name();
		record.scale = scale;
		record.translate = translate;
		if (mergedObject > 0)
		{
			MergedObjectRecord merged = new MergedObjectRecord();
			merged.objectId = mergedObject;
			merged.count90CCWRotations = 0;
			record.mergedObjects = Arrays.asList(merged);
		}

		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId);
		assertNotNull("the fake built an unusable busy citizen", definition);
		return definition;
	}

	private static PointRecord point(int x, int y, int plane)
	{
		PointRecord p = new PointRecord();
		p.x = x;
		p.y = y;
		p.plane = plane;
		return p;
	}
}
