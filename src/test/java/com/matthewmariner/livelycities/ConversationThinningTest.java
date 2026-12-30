package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The crowd-density dial keeps or drops a scripted conversation as one unit.
 *
 * <p>Written because it did not. {@code EntityScene} asked {@link CrowdDensity} about
 * each record's own uuid, and nothing grouped a set piece's cast, so Normal and Sparse
 * cut queues, the Falador protest and the strolling couples at random while their
 * scripts kept time and skipped the missing speakers. On the shipped data that left
 * two of the eight pump-queue speakers at Sparse, one partner of a Falador couple
 * walking the loop alone at Normal, and both partners of the Varrock palace couple
 * gone at Normal while their neighbours' replies went on arriving without questions.
 *
 * <p>The rule now: a record with a line in a conversation is thinned by
 * {@link Conversation#thinningHashOf} of that conversation's file and id (the first
 * one in file order, if it speaks in several), and every other record by its own
 * {@link EntityDefinition#stableHash()}, exactly as before.
 *
 * <p>Mutations, each red here:
 * <ul>
 *   <li>{@code EntityScene.keptByDensity} asking {@code entity.getDefinition().stableHash()}
 *       again: {@link #everyShippedConversationIsKeptWholeOrDroppedWhole} and
 *       {@link #aSpeakerIsThinnedByItsFirstConversationAndEveryoneElseByTheirOwnUuid}.</li>
 *   <li>{@code allowedByConfig} calling {@code density.keeps(definition.stableHash())}
 *       directly instead of {@code keptByDensity}, which the shipped-data tests cannot
 *       see because they do not run a visibility pass:
 *       {@link #theVisibilityPassThinsAConversationAsOneUnit}.</li>
 *   <li>{@code LivelyEntity.thinningHash} taking the <i>last</i> conversation instead
 *       of the first: {@link #aSpeakerIsThinnedByItsFirstConversationAndEveryoneElseByTheirOwnUuid}
 *       (through its fixture; no shipped figure speaks in two scripts).</li>
 *   <li>{@code Conversation.thinningHashOf} ignoring the region file: the same test,
 *       through its two-files fixture.</li>
 * </ul>
 */
public class ConversationThinningTest
{
	private static final int VARROCK_NORTH = 12853;
	private static final int VARROCK_SOUTH = 12852;
	private static final WorldPoint PLAYER = new WorldPoint(3220, 3420, 0);

	private static final CrowdDensity[] THINNING = {CrowdDensity.NORMAL, CrowdDensity.SPARSE};

	/**
	 * At every level of the dial, every shipped conversation is either all there or not
	 * there at all.
	 */
	@Test
	public void everyShippedConversationIsKeptWholeOrDroppedWhole()
	{
		int conversations = 0;
		int split = 0;
		StringBuilder failures = new StringBuilder();

		for (Wired region : shippedRegions())
		{
			for (Conversation conversation : region.conversations)
			{
				conversations++;
				for (CrowdDensity density : CrowdDensity.values())
				{
					int kept = 0;
					int cast = 0;
					for (int line = 0; line < conversation.size(); line++)
					{
						LivelyEntity speaker = conversation.speakerOf(line);
						assertNotNull("every shipped line has a speaker", speaker);
						cast++;
						if (EntityScene.keptByDensity(speaker, density))
						{
							kept++;
						}
					}
					if (kept != 0 && kept != cast)
					{
						split++;
						failures.append("\n  ").append(region.regionId).append(' ')
							.append(conversation.getDefinition().getId()).append(" at ").append(density)
							.append(": ").append(kept).append(" of ").append(cast).append(" lines kept");
					}
				}
			}
		}

		assertTrue("the shipped data has to have conversations for this to mean anything: "
			+ conversations, conversations >= 10);
		assertEquals("conversations split by the density dial:" + failures, 0, split);
	}

	/**
	 * The key itself, recomputed from the region file rather than read back from the
	 * wrapper: a speaker goes by the first conversation in file order that names it, and
	 * everybody else by their own uuid, so thinning a plain citizen is exactly what it
	 * was before conversations existed.
	 *
	 * <p>The fixture half covers the two cases the shipped data does not contain: one
	 * figure in two scripts, and two files that each use the same conversation id.
	 */
	@Test
	public void aSpeakerIsThinnedByItsFirstConversationAndEveryoneElseByTheirOwnUuid()
	{
		int plain = 0;
		int speakers = 0;
		for (Wired region : shippedRegions())
		{
			Map<UUID, String> firstConversation = new HashMap<>();
			for (ConversationDefinition conversation : region.definition.getConversations())
			{
				for (ConversationDefinition.Line line : conversation.getLines())
				{
					firstConversation.putIfAbsent(line.getSpeaker(), conversation.getId());
				}
			}

			for (LivelyEntity entity : region.entities)
			{
				EntityDefinition definition = entity.getDefinition();
				if (definition.isNostalgia())
				{
					// Named a density by hand and never hashed: NostalgiaMarketTest.
					continue;
				}
				String conversation = firstConversation.get(definition.getUuid());
				long expected = conversation == null
					? definition.stableHash()
					: Conversation.thinningHashOf(region.regionId, conversation);
				if (conversation == null)
				{
					plain++;
				}
				else
				{
					speakers++;
				}
				for (CrowdDensity density : CrowdDensity.values())
				{
					assertEquals(definition.label() + " at " + density,
						density.keeps(expected), EntityScene.keptByDensity(entity, density));
				}
				assertEquals(definition.label(), expected, entity.thinningHash());
			}
		}
		assertTrue("both kinds have to be present: " + plain + " plain, " + speakers + " speakers",
			plain > 200 && speakers > 50);

		// One figure with a line in two scripts, filed in two regions that both use the
		// id "queue". Two scripts that share an id across files must not share a verdict
		// by accident, so the key has to see the file.
		FakeRegions regions = new FakeRegions();
		EntityDefinition both = regions.citizen(VARROCK_NORTH, 3221, 3420, 0);
		EntityDefinition other = regions.citizen(VARROCK_NORTH, 3222, 3420, 0);
		List<LivelyEntity> north = wrap(both, other);
		Conversation.wire(VARROCK_NORTH, List.of(
			FakeRegions.conversation("queue", 6, FakeRegions.line(other, "Is it moving?")),
			FakeRegions.conversation("protest", 6, FakeRegions.line(both, "Pets!"),
				FakeRegions.line(other, "Pets!"))), north);
		assertEquals("a second script does not move a figure out of its first",
			Conversation.thinningHashOf(VARROCK_NORTH, "protest"), north.get(0).thinningHash());
		assertEquals("the first script in file order is the one that counts, not the first line",
			Conversation.thinningHashOf(VARROCK_NORTH, "queue"), north.get(1).thinningHash());
		assertTrue("and the file is part of the key",
			Conversation.thinningHashOf(VARROCK_NORTH, "queue")
				!= Conversation.thinningHashOf(VARROCK_SOUTH, "queue"));
	}

	/**
	 * Strollers on one route and phase are a couple, and every shipped couple is cast in
	 * one conversation, which is what keeps it together without a rule of its own. A
	 * couple that walked in silence would be thinned per figure again; this says so.
	 */
	@Test
	public void everyShippedCoupleSharesOneVerdict()
	{
		int couples = 0;
		for (Wired region : shippedRegions())
		{
			Map<String, List<LivelyEntity>> byWalk = new LinkedHashMap<>();
			for (LivelyEntity entity : region.entities)
			{
				EntityDefinition definition = entity.getDefinition();
				if (definition.getRoute() != null)
				{
					byWalk.computeIfAbsent(definition.getRoute().getId() + "@" + definition.getRoutePhaseTicks(),
						k -> new ArrayList<>()).add(entity);
				}
			}
			for (Map.Entry<String, List<LivelyEntity>> walk : byWalk.entrySet())
			{
				if (walk.getValue().size() < 2)
				{
					continue;
				}
				couples++;
				long key = walk.getValue().get(0).thinningHash();
				for (LivelyEntity partner : walk.getValue())
				{
					assertEquals(region.regionId + " " + walk.getKey() + ": "
							+ partner.getDefinition().label() + " is thinned apart from its partner",
						key, partner.thinningHash());
				}
			}
		}
		assertTrue("the shipped data has strolling couples: " + couples, couples >= 4);
	}

	/**
	 * Grouping coarsens the dial: a fourteen-strong protest is one draw rather than
	 * fourteen. The share the dial keeps of the whole shipped roster still has to read as
	 * the level it names, so the bands here are what Normal and Sparse may honestly be
	 * called. When this was written the 388 shipped records came out at 69.8% for Normal
	 * and 33.2% for Sparse, with 16 conversations drawn as units; eight points either
	 * side is room for a few more set pieces, and not room for a dial that keeps
	 * everyone or nobody.
	 *
	 * <p>Mutation: {@code CrowdDensity.keeps} returning {@code true} below 100 went red
	 * here at both levels.
	 */
	@Test
	public void theDialStillKeepsRoughlyItsShareOfTheShippedRoster()
	{
		int total = 0;
		Map<CrowdDensity, Integer> kept = new HashMap<>();
		for (Wired region : shippedRegions())
		{
			for (LivelyEntity entity : region.entities)
			{
				if (entity.getDefinition().isNostalgia())
				{
					// The markets' share is authored, tier by tier, and not the dial's draw.
					continue;
				}
				total++;
				for (CrowdDensity density : CrowdDensity.values())
				{
					if (EntityScene.keptByDensity(entity, density))
					{
						kept.merge(density, 1, Integer::sum);
					}
				}
			}
		}

		assertEquals(total, (int) kept.get(CrowdDensity.FULL));
		assertEquals(total, (int) kept.get(CrowdDensity.CROWDED));
		for (CrowdDensity density : THINNING)
		{
			double share = 100.0 * kept.getOrDefault(density, 0) / total;
			assertTrue(density + " kept " + String.format("%.1f", share) + "% of the shipped " + total
					+ ", expected within 8 points of " + density.getKeepPercent() + "%",
				Math.abs(share - density.getKeepPercent()) <= 8.0);
		}
		assertTrue("the levels still nest",
			kept.get(CrowdDensity.SPARSE) < kept.get(CrowdDensity.NORMAL));
	}

	/**
	 * Through the visibility pass itself, because the shipped-data tests above call
	 * {@link EntityScene#keptByDensity} directly and would not notice the pass going
	 * round it. Ten two-hander scripts at Sparse: some kept, some dropped, none halved.
	 */
	@Test
	public void theVisibilityPassThinsAConversationAsOneUnit()
	{
		FakeClient client = new FakeClient();
		FakeRegions regions = new FakeRegions();
		FakeConfig config = new FakeConfig();
		EntityScene scene = new EntityScene(client, regions, config, config.overrides());
		FakeWorldView view = FakeWorldView.around(PLAYER, VARROCK_NORTH);

		List<EntityDefinition> cast = new ArrayList<>();
		List<ConversationDefinition> scripts = new ArrayList<>();
		for (int i = 0; i < 10; i++)
		{
			EntityDefinition asks = regions.citizen(VARROCK_NORTH, 3212 + i, 3418, 0);
			EntityDefinition answers = regions.citizen(VARROCK_NORTH, 3212 + i, 3422, 0);
			cast.add(asks);
			cast.add(answers);
			scripts.add(FakeRegions.conversation("pair-" + i, 6,
				FakeRegions.line(asks, "Is this the queue?"), FakeRegions.line(answers, "It is now.")));
		}
		regions.file(VARROCK_NORTH, cast, scripts);
		config.setCrowdDensity(CrowdDensity.SPARSE);

		scene.syncRegions(view);
		VisibilityPasses.settle(scene, PLAYER, view);

		int whole = 0;
		int gone = 0;
		for (int i = 0; i < cast.size(); i += 2)
		{
			boolean asks = scene.wrapperFor(cast.get(i)).isActive();
			boolean answers = scene.wrapperFor(cast.get(i + 1)).isActive();
			assertEquals("pair-" + (i / 2) + " was halved at Sparse", asks, answers);
			if (asks)
			{
				whole++;
			}
			else
			{
				gone++;
			}
		}
		assertTrue("Sparse has to keep some and drop some for this to show anything: "
			+ whole + " kept, " + gone + " dropped", whole > 0 && gone > 0);
	}

	private static List<LivelyEntity> wrap(EntityDefinition... definitions)
	{
		FakeClient client = new FakeClient();
		List<LivelyEntity> out = new ArrayList<>();
		for (EntityDefinition definition : definitions)
		{
			out.add(new LivelyEntity(client, definition));
		}
		return out;
	}

	/** Every shipped region file, wired the way {@code EntityScene.ensureBuilt} wires it. */
	private static List<Wired> shippedRegions()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		FakeClient client = new FakeClient();
		List<Wired> out = new ArrayList<>();
		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			assertNotNull("region " + regionId + " failed to load", region);
			List<LivelyEntity> entities = new ArrayList<>();
			for (EntityDefinition definition : region.getEntities())
			{
				entities.add(new LivelyEntity(client, definition));
			}
			out.add(new Wired(regionId, region, entities,
				Conversation.wire(regionId, region.getConversations(), entities)));
		}
		return out;
	}

	private static final class Wired
	{
		private final int regionId;
		private final RegionDefinition definition;
		private final List<LivelyEntity> entities;
		private final List<Conversation> conversations;

		Wired(int regionId, RegionDefinition definition, List<LivelyEntity> entities,
			List<Conversation> conversations)
		{
			this.regionId = regionId;
			this.definition = definition;
			this.entities = entities;
			this.conversations = conversations;
		}
	}
}
