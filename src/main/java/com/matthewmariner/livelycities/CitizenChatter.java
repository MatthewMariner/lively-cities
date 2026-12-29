package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Constants;
import net.runelite.api.coords.WorldPoint;

/**
 * Decides who is saying something, and for how long.
 *
 * <p><b>The off switches were built before the feature, on purpose.</b> Overhead
 * text was the predecessor's single loudest complaint — 144 upvotes on "please add
 * an option to shut them up", a mute toggle its author promised and never shipped,
 * and upstream issue #35 still open on release day plus a year. So the dials are
 * not a follow-up to this class; they are its parameters, and every one of them is
 * consulted on every pass:
 *
 * <ul>
 *   <li>{@link LivelyCitiesConfig#overheadText()} — the hard off switch. False
 *       means no rolls at all <i>and</i> every remark already up is cleared, so
 *       turning it off is silence now rather than silence when the last dwell
 *       expires.</li>
 *   <li>{@link CitizenOverrides} — the per-citizen mute, at the granularity people
 *       actually complained at.</li>
 *   <li>{@link LivelyCitiesConfig#remarkIntervalTicks()} and
 *       {@link LivelyCitiesConfig#remarkDwellTicks()} — the cadence.</li>
 *   <li>{@link LivelyCitiesConfig#chatterRadius()} — the distance limit.</li>
 *   <li>{@link LivelyCitiesConfig#maxConcurrentRemarks()} — the cap that stops a
 *       crowd becoming a wall of text. It limits the random remarks; a scripted
 *       line is never refused by it, though it counts against it (see
 *       <b>Conversations</b> below).</li>
 * </ul>
 *
 * <p><b>The defaults are the predecessor's timings converted into this plugin's
 * clock</b>, which is the one thing about its chatter that was reported as feeling
 * right: a chance once a minute, only within 15 tiles, a remark readable for a few
 * seconds. Its numbers were <i>not</i> in the same units as ours and the conversion
 * is written out on each constant below — see {@link #DEFAULT_ROLL_INTERVAL_TICKS}
 * and {@link #DEFAULT_DWELL_TICKS}, and {@link #effectiveDwellTicks} for the clamp
 * that makes a saturating combination unreachable however the numbers are edited.
 * What is new is that all four are dials, that there is a cap at all, and that the
 * roll is a per-citizen chance rather than a certainty.
 *
 * <p><b>The pass order is deliberate.</b> Expire, then count, then place any
 * conversation lines due this tick, then roll, then admit nearest-first up to the
 * cap. Expiring first means a citizen whose remark ends on the same tick another
 * wants to start does not block it; placing scripted lines before the roll means
 * the random remarks are admitted against a count that already includes them;
 * admitting nearest-first means the cap sheds the far edge
 * of a crowd rather than whichever citizen the region file happened to list last —
 * the same rule {@link EntityScene#updateVisibility} uses for the object cap, for
 * the same reason.
 *
 * <p><b>Conversations</b> ({@link ConversationDefinition}) are the scripted half:
 * which line is up is a pure function of this class's tick ({@link #lineIndexAt}),
 * paced by the same interval dial as the random remarks
 * ({@link #conversationStepTicks}), and the hard off switch, the per-citizen mute
 * and the radius all apply to them. A line whose speaker may not speak is skipped
 * and the script keeps time.
 *
 * <p><b>The concurrent cap is the one switch a script is exempt from</b>, and only
 * half exempt. A line is said whether or not the cap is full, because a dialogue
 * that drops lines whenever the street is busy reads as broken rather than as
 * quiet: the reply arrives to a question nobody asked. But a line on screen still
 * counts as somebody talking, so a random remark only starts while the total,
 * scripted lines included, is under the cap. However busy a set piece is, random
 * chatter cannot pile up on top of it; what can exceed the cap is the script
 * itself, and {@link #conversationDwellTicks} keeps that to two bubbles per
 * conversation.
 *
 * <p><b>The clock is the game tick and nothing else.</b> {@link #onGameTick} is
 * called from {@link EntityScene#onGameTick} and from nowhere else;
 * {@link #onSettingsChanged} exists so a settings change can take effect at once
 * <i>without</i> advancing it. RuneLite posts one {@code ConfigChanged} per key, so
 * switching profiles posts one per item this plugin owns — and a chatter clock that
 * advanced on those would run cadence at about thirty times speed for a moment,
 * which is the same bug the walkers already had and which is why
 * {@code onSettingsChanged} exists on the scene at all.
 *
 * <p><b>Client-thread-free.</b> Nothing here touches the client; it reads
 * {@link LivelyEntity#isActive()}, which does, so callers are on the client thread
 * anyway.
 */
@Slf4j
final class CitizenChatter
{
	/**
	 * Milliseconds in one game tick: {@link Constants#GAME_TICK_LENGTH}, 600.
	 *
	 * <p>Named here, and used in the arithmetic below rather than in prose, because
	 * every timing constant in this class is a wall-clock duration expressed in game
	 * ticks and <b>the units are exactly what got this wrong once already</b>. The
	 * client's other clock is the <i>client</i> tick,
	 * {@link Constants#CLIENT_TICK_LENGTH} = 20ms — thirty of them to a game tick —
	 * and reading one figure as the other is a thirtyfold error in a number nobody
	 * looks at twice.
	 */
	static final int TICK_MILLIS = Constants.GAME_TICK_LENGTH;

	/**
	 * Game ticks between a citizen's chances to say something: 100, i.e. one minute.
	 *
	 * <p><b>Converted from the predecessor's cadence, not copied from it.</b> Its
	 * roll interval was 60 <b>wall-clock seconds</b>, which is
	 * {@code 60000 / 600 = 100} of this plugin's game ticks. An earlier revision
	 * shipped the bare figure {@code 60} as game ticks — 36 seconds — which is the
	 * interval half of the unit error described on {@link #DEFAULT_DWELL_TICKS}.
	 */
	static final int DEFAULT_ROLL_INTERVAL_TICKS = 60_000 / TICK_MILLIS;

	/** The tightest cadence worth offering: once every 10 ticks, i.e. 6 seconds. */
	static final int MIN_ROLL_INTERVAL_TICKS = 10;

	/**
	 * The loosest: once every 600 ticks, i.e. six minutes. Past this the feature is
	 * indistinguishable from the hard off switch, which already exists — a dial
	 * whose far end duplicates another control is a dial that misleads.
	 */
	static final int MAX_ROLL_INTERVAL_TICKS = 600;

	/**
	 * How long a remark stays on screen: 8 game ticks, i.e. 4.8 seconds.
	 *
	 * <p><b>This is the constant the unit error landed on.</b> The predecessor's
	 * dwell was 120 <b>client</b> ticks —
	 * {@code 120 * 20ms} = 2.4 seconds — and it shipped here as 120 <b>game</b>
	 * ticks, {@code 120 * 600ms} = 72 seconds: exactly thirty times too long,
	 * because that is the ratio of the two clocks. Worse than long, it was longer
	 * than the roll interval it shipped beside (36 seconds), so a bubble could never
	 * expire before its citizen's next chance to speak and the overhead text
	 * saturated permanently — which is the one complaint this whole feature exists to
	 * answer.
	 *
	 * <p><b>Where 8 comes from.</b> Not from the 2.4-second conversion, which is the
	 * predecessor's number and is too short to read: the longest line in the shipped
	 * dataset is 11 words, which needs about 3.3 seconds at an unhurried 200 words a
	 * minute, and a bubble that appears while the player is looking somewhere else
	 * needs a second or so on top before anybody starts reading it. Call it 4.8
	 * seconds, i.e. {@code 4800 / 600} = 8 game ticks. The median shipped line is 5
	 * words, so the typical remark is up for roughly twice as long as it takes to
	 * read. It is 8% of {@link #DEFAULT_ROLL_INTERVAL_TICKS}, which is what
	 * "comfortably shorter than the interval" means here.
	 */
	static final int DEFAULT_DWELL_TICKS = 4_800 / TICK_MILLIS;

	/**
	 * The shortest dwell worth offering: 5 ticks, 3 seconds. Below this the longest
	 * shipped remark is off the screen before it can be read.
	 */
	static final int MIN_DWELL_TICKS = 5;

	/**
	 * The longest: 30 ticks, 18 seconds.
	 *
	 * <p>A judgement, and a much smaller one than it used to be. 18 seconds is over
	 * five times what the longest shipped line needs, which covers anyone who reads
	 * slowly or wants to screenshot it; past that a bubble stops reading as somebody
	 * saying something and starts reading as a label stuck to their head. The
	 * previous ceiling was 600 ticks — six minutes — which was only ever plausible
	 * while these numbers were being read as client ticks.
	 *
	 * <p>It is deliberately still <i>above</i> {@link #MIN_ROLL_INTERVAL_TICKS}, so
	 * the pair {@code (dwell 30, interval 10)} remains something a user can ask for
	 * and {@link #effectiveDwellTicks} remains a clamp that really fires rather than
	 * unreachable code.
	 */
	static final int MAX_DWELL_TICKS = 30;

	/**
	 * Tiles from the player inside which a citizen may start talking: 15, the
	 * predecessor's figure and comfortably inside the default 25-tile cull radius,
	 * so the citizens that talk are the ones a player is actually standing among.
	 */
	static final int DEFAULT_RADIUS_TILES = 15;

	static final int MIN_RADIUS_TILES = 1;

	/**
	 * Remarks on screen at once: 3.
	 *
	 * <p>This is the number that stops "ambience" being "a wall of text", and it is
	 * the guard that holds whatever the cadence dials are set to. Take 40 talking
	 * citizens in view: at the tightest cadence the dials allow — a 10-tick roll and
	 * the 9-tick dwell {@link #effectiveDwellTicks} leaves of it — a
	 * {@link #REMARK_CHANCE_PERCENT} chance puts about nine bubbles on screen at once
	 * without a cap (40 x 25% x 9/10), and the saturating combination this class used
	 * to default to put every one of those 40 up and left them there. Three is the
	 * number that makes both of those the same, bounded thing.
	 */
	static final int DEFAULT_MAX_CONCURRENT = 3;

	static final int MIN_MAX_CONCURRENT = 1;

	/** The most bubbles the dial will allow, for anyone who wants a market square. */
	static final int MAX_MAX_CONCURRENT = 12;

	/**
	 * The chance, in percent, that an eligible citizen says something on its due
	 * tick.
	 *
	 * <p>Not a dial: the two things a user actually wants to control are how often
	 * they get a chance ({@code remarkIntervalTicks}) and how many can be on screen
	 * ({@code maxConcurrentRemarks}), and a third multiplier interacting with both
	 * would make neither predictable. A quarter, so a citizen with something to say
	 * speaks roughly once every four intervals — about once every four minutes at the
	 * default one-minute cadence.
	 */
	static final int REMARK_CHANCE_PERCENT = 25;

	/**
	 * Game ticks between a <b>nostalgia-market</b> figure's chances to call out, at the
	 * default cadence: 20, i.e. 12 seconds. A street market was loud, and at the ordinary
	 * cadence a seller would speak once in four minutes. In a small group that is a call
	 * about every 15 seconds each; in a full market more of them want to call than
	 * {@link #MARKET_MAX_CONCURRENT} allows, and they take turns. Scaled by the same dial
	 * as everything else, see {@link #marketIntervalTicks}.
	 */
	static final int MARKET_INTERVAL_TICKS = 20;

	/**
	 * The chance a market figure wants to call out on its due tick. Under 100 so that a
	 * small market does not repeat itself on a fixed beat.
	 */
	static final int MARKET_CHANCE_PERCENT = 80;

	/**
	 * Market calls on screen at once: 5, counted apart from
	 * {@code maxConcurrentRemarks}. Apart, because sharing one budget would let a loud
	 * market silence the townsfolk around it for good. A haggle's lines are not counted
	 * against it, unlike a street conversation's against the street's: three haggles can
	 * keep six lines up at the chatty end of the dials, and counting them left the
	 * sellers no calls of their own.
	 */
	static final int MARKET_MAX_CONCURRENT = 5;

	private final LivelyCitiesConfig config;
	private final CitizenOverrides overrides;

	/**
	 * Game ticks since this chatter started. Its own counter rather than
	 * {@code client.getTickCount()} so the class stays client-free and so the
	 * cadence restarts cleanly on a scene invalidation instead of inheriting a
	 * phase from before the player logged in.
	 */
	private int tick;

	/**
	 * Reused between passes so the per-tick allocation is one growable list rather
	 * than one per pass. The pass runs every game tick over every entity in scope.
	 */
	private final List<LivelyEntity> candidates = new ArrayList<>();

	/** {@link #candidates}, for the market figures, which fill slots of their own. */
	private final List<LivelyEntity> marketCandidates = new ArrayList<>();

	/**
	 * The conversations with a speaker in this pass's entity list, each once.
	 * Reused for the same reason as {@link #candidates}; a handful at most, so
	 * {@code contains} is the cheapest dedupe there is.
	 */
	private final List<Conversation> scheduled = new ArrayList<>();

	CitizenChatter(LivelyCitiesConfig config, CitizenOverrides overrides)
	{
		this.config = config;
		this.overrides = overrides;
	}

	/**
	 * One game tick of chatter.
	 *
	 * @param entities       the entities in scope — the live list, filtered here on
	 *                       {@link LivelyEntity#isActive()} so a citizen that is not
	 *                       on screen cannot be talking
	 * @param playerLocation the local player's tile, never null
	 * @return how many remarks are on screen when this returns
	 */
	int onGameTick(List<LivelyEntity> entities, WorldPoint playerLocation)
	{
		tick++;

		if (!config.overheadText())
		{
			// The hard off switch. Clearing rather than merely not rolling is the
			// difference between "off" and "off in two minutes".
			silence(entities);
			return 0;
		}

		int interval = effectiveIntervalTicks(config.remarkIntervalTicks());
		int dwell = effectiveDwellTicks(config.remarkDwellTicks(), config.remarkIntervalTicks());
		int radius = clamp(config.chatterRadius(), MIN_RADIUS_TILES, RenderPolicy.MAX_CULL_RADIUS);
		int cap = clamp(config.maxConcurrentRemarks(), MIN_MAX_CONCURRENT, MAX_MAX_CONCURRENT);

		Set<UUID> muted = overrides.mutedUuids();

		int marketInterval = marketIntervalTicks(config.remarkIntervalTicks());
		int marketDwell = Math.min(dwell, marketInterval - 1);

		candidates.clear();
		marketCandidates.clear();
		scheduled.clear();

		// Expire everybody first. A remark ending this tick must not hold a slot
		// against a line or a remark starting this tick.
		for (int i = 0; i < entities.size(); i++)
		{
			LivelyEntity entity = entities.get(i);
			CitizenRemarks remarks = entity.getRemarks();
			if (remarks == null)
			{
				continue;
			}

			if (!entity.isActive())
			{
				// Not on screen. despawn() already cleared any remark; this is the
				// belt to that braces, and it costs a field read.
				remarks.clear();
				continue;
			}

			remarks.expire(tick);

			// Each conversation once, however many of its speakers are in scope.
			List<Conversation> parts = entity.getConversations();
			for (int c = 0; c < parts.size(); c++)
			{
				Conversation conversation = parts.get(c);
				if (!scheduled.contains(conversation))
				{
					scheduled.add(conversation);
				}
			}
		}

		// Scripted lines go first and the cap does not refuse them (see the class
		// javadoc), but each one counts as talking, so the random pass below is
		// admitted against a total that already includes them.
		int lines = 0;
		for (int i = 0; i < scheduled.size(); i++)
		{
			if (placeLine(scheduled.get(i), playerLocation, muted, radius, dwell))
			{
				lines++;
			}
		}
		scheduled.clear();

		int talking = 0;
		int marketTalking = 0;
		int haggling = 0;

		for (int i = 0; i < entities.size(); i++)
		{
			LivelyEntity entity = entities.get(i);
			CitizenRemarks remarks = entity.getRemarks();
			if (remarks == null || !entity.isActive())
			{
				continue;
			}

			boolean market = entity.getDefinition().isMarket();
			if (remarks.isTalking())
			{
				if (!market)
				{
					talking++;
				}
				else if (remarks.isScripted())
				{
					haggling++;
				}
				else
				{
					marketTalking++;
				}
				continue;
			}

			if (remarks.size() == 0)
			{
				// A conversation speaker with nothing of its own to say at random.
				continue;
			}

			if (muted.contains(entity.getDefinition().getUuid()))
			{
				continue;
			}

			boolean due = remarks.dueAt(tick, market ? marketInterval : interval);
			if (!due && !remarks.isWaiting())
			{
				continue;
			}

			if (distanceFromPlayer(playerLocation, entity) > radius)
			{
				continue;
			}

			// Rolled for every eligible citizen, before the cap — see
			// CitizenRemarks.rolls.
			boolean wants = due && remarks.rolls(market ? MARKET_CHANCE_PERCENT : REMARK_CHANCE_PERCENT);
			if (!market)
			{
				if (wants)
				{
					candidates.add(entity);
				}
				continue;
			}

			// A seller with no free slot waits for one instead of losing its turn, or the
			// ones whose turn falls while the slots are full would never be heard.
			if (wants)
			{
				remarks.await();
			}
			if (remarks.isWaiting() && remarks.hasPaused(tick))
			{
				marketCandidates.add(entity);
			}
		}

		if (lines > 0 && log.isDebugEnabled())
		{
			log.debug("chatter: {} conversation line(s) started, {} on screen of at most {}",
				lines, talking, cap);
		}

		// Nearest first, so the cap sheds the far edge of the crowd. A market goes by who has
		// waited longest since its last call, and by distance only between equals.
		Comparator<LivelyEntity> nearest =
			Comparator.comparingInt(e -> distanceFromPlayer(playerLocation, e));
		Comparator<LivelyEntity> longestQuiet = Comparator.comparingInt(e -> e.getRemarks().calledAt());
		return haggling
			+ fill(candidates, talking, cap, dwell, nearest)
			+ fill(marketCandidates, marketTalking, MARKET_MAX_CONCURRENT, marketDwell,
				longestQuiet.thenComparing(nearest));
	}

	/**
	 * Starts remarks until a budget is full.
	 *
	 * @param talking how many of this kind are already up
	 * @param order   who goes first
	 * @return how many are up when this returns
	 */
	private int fill(
		List<LivelyEntity> candidates,
		int talking,
		int cap,
		int dwell,
		Comparator<LivelyEntity> order)
	{
		if (candidates.isEmpty() || talking >= cap)
		{
			return talking;
		}

		candidates.sort(order);

		int started = 0;
		for (int i = 0; i < candidates.size() && talking < cap; i++)
		{
			CitizenRemarks remarks = candidates.get(i).getRemarks();
			if (remarks == null)
			{
				continue;
			}
			remarks.say(tick, dwell);
			talking++;
			started++;
		}

		if (started > 0 && log.isDebugEnabled())
		{
			log.debug("chatter: {} remark(s) started, {} wanted to, {} on screen of at most {}",
				started, candidates.size(), talking, cap);
		}

		return talking;
	}

	/**
	 * Says a conversation's line on the tick its slot begins, if its speaker may.
	 *
	 * <p>The line is a pure function of the tick ({@link #lineIndexAt}); nothing here
	 * remembers what was said last. So a line that is skipped — the speaker muted,
	 * off screen or too far away — is simply not shown, and the next slot still goes
	 * to the next line. The script keeps time whoever is listening. A full cap is not
	 * a reason to skip one: see the class javadoc.
	 *
	 * @return true if this put a new bubble on screen; a speaker already talking has its
	 * bubble replaced, which adds none
	 */
	private boolean placeLine(
		Conversation conversation,
		WorldPoint playerLocation,
		Set<UUID> muted,
		int radius,
		int dwell)
	{
		int step = conversationStepTicks(
			conversation.getDefinition().getEveryTicks(), config.remarkIntervalTicks());
		if (Math.floorMod(tick, step) != 0)
		{
			return false;
		}

		int line = lineIndexAt(tick, step, conversation.size());
		LivelyEntity speaker = conversation.speakerOf(line);
		if (speaker == null)
		{
			return false;
		}

		if (!eligible(speaker, playerLocation, muted, radius))
		{
			return false;
		}

		CitizenRemarks remarks = speaker.getRemarks();
		boolean already = remarks.isTalking();
		remarks.sayLine(conversation.textOf(line), tick, conversationDwellTicks(dwell, step));
		return !already;
	}

	/**
	 * Whether a citizen may say a line now, by every rule a scripted line answers to:
	 * it has a remarks holder, it is on screen (which a hidden, thinned, unticked or
	 * out-of-range citizen is not), it is not muted, and it is inside the chatter
	 * radius. The hard off switch is the caller's: {@link #onGameTick} has already
	 * returned when it is off, and {@link #maySpeak} asks it first.
	 */
	private static boolean eligible(LivelyEntity speaker, WorldPoint playerLocation, Set<UUID> muted, int radius)
	{
		return speaker.getRemarks() != null
			&& speaker.isActive()
			&& !muted.contains(speaker.getDefinition().getUuid())
			&& distanceFromPlayer(playerLocation, speaker) <= radius;
	}

	/**
	 * Whether a citizen may say something right now, outside the tick: the hard off
	 * switch, then {@link #eligible} with the dials as they are now.
	 *
	 * <p>For {@link QueueComplaints}, which reacts to the player between ticks and
	 * must be silent in exactly the cases a conversation line would be.
	 */
	boolean maySpeak(LivelyEntity speaker, WorldPoint playerLocation)
	{
		if (!config.overheadText())
		{
			return false;
		}
		int radius = clamp(config.chatterRadius(), MIN_RADIUS_TILES, RenderPolicy.MAX_CULL_RADIUS);
		return eligible(speaker, playerLocation, overrides.mutedUuids(), radius);
	}

	/**
	 * Puts a line over a citizen's head now, if {@link #maySpeak} lets it, for the
	 * user's dwell, through the same {@link CitizenRemarks#sayLine} a scripted line
	 * uses — so it is drawn by {@link ChatterOverlay} like any other, and the speaker's
	 * next scripted line replaces it as it would any other.
	 *
	 * @return true if the line went up; false, and nothing changed, if any gate failed
	 */
	boolean sayNow(LivelyEntity speaker, String text, WorldPoint playerLocation)
	{
		if (!maySpeak(speaker, playerLocation))
		{
			return false;
		}
		int dwell = effectiveDwellTicks(config.remarkDwellTicks(), config.remarkIntervalTicks());
		speaker.getRemarks().sayLine(text, tick, dwell);
		return true;
	}

	/**
	 * How far a citizen is from the player, for the chatter radius and for the
	 * nearest-first order.
	 *
	 * <p>Measured from the tile the cull check uses, so "near enough to talk" and
	 * "near enough to render" are the same kind of question. That is the authored
	 * tile for everything but a stroller: a wandering citizen can be up to
	 * {@link RenderPolicy#DATASET_OVERHANG_ALLOWANCE} tiles from it, and deriving
	 * this from its live position instead would make it start and stop being
	 * eligible mid-stride. A stroller is judged where its route has it, as it is
	 * for rendering — see {@link LivelyEntity#currentTile()}.
	 *
	 * <p><b>The one place chatter measures distance.</b> Random remarks and
	 * conversation lines both ask it, and so does the nearest-first order, so a
	 * stroller's live tile reaches all three at once.
	 */
	private static int distanceFromPlayer(WorldPoint playerLocation, LivelyEntity entity)
	{
		return RenderPolicy.tileDistance(playerLocation, entity.currentTile());
	}

	/**
	 * Re-applies the hard off switch without advancing the clock.
	 *
	 * <p>Called from {@link EntityScene#onSettingsChanged} so that unticking
	 * "Overhead chatter" clears the bubbles on the click rather than on the next
	 * game tick. It deliberately does nothing else: a settings change is not a
	 * tick, and starting a remark here would let a user produce chatter by dragging
	 * a slider.
	 */
	void onSettingsChanged(List<LivelyEntity> entities)
	{
		if (!config.overheadText())
		{
			silence(entities);
		}
	}

	/**
	 * Forgets the cadence. Called when the scene is invalidated or torn down, so a
	 * fresh login starts a fresh phase rather than inheriting one from the last
	 * world.
	 */
	void reset()
	{
		tick = 0;
		candidates.clear();
		marketCandidates.clear();
		scheduled.clear();
	}

	/** @return the chatter clock, for tests and log lines */
	int getTick()
	{
		return tick;
	}

	/**
	 * The roll interval this class will actually use for a configured value.
	 *
	 * @param requested whatever the config holds, from the slider or from a
	 *                  hand-edited profile
	 * @return the value inside {@link #MIN_ROLL_INTERVAL_TICKS} ..
	 * {@link #MAX_ROLL_INTERVAL_TICKS}, so {@link CitizenRemarks#dueAt} can never be
	 * handed a zero to take a modulo of
	 */
	static int effectiveIntervalTicks(int requested)
	{
		return clamp(requested, MIN_ROLL_INTERVAL_TICKS, MAX_ROLL_INTERVAL_TICKS);
	}

	/**
	 * {@link #MARKET_INTERVAL_TICKS} scaled by the user's dial, like a conversation's
	 * step, so "Chance every" quiets a market along with everything else. Floored at
	 * {@link #MIN_ROLL_INTERVAL_TICKS}, which leaves room for a readable dwell.
	 */
	static int marketIntervalTicks(int requestedInterval)
	{
		int scaled = Math.round((float) MARKET_INTERVAL_TICKS
			* effectiveIntervalTicks(requestedInterval) / DEFAULT_ROLL_INTERVAL_TICKS);
		return Math.max(MIN_ROLL_INTERVAL_TICKS, scaled);
	}

	/**
	 * The dwell this class will actually use, which depends on the interval.
	 *
	 * <p><b>A dwell at least as long as the interval saturates the screen, so it is
	 * not merely a bad setting — it is an unreachable one.</b> The pass expires a
	 * remark before it asks whether the citizen is due, so at {@code dwell == interval}
	 * a citizen that keeps rolling successfully is never silent for a single tick, and
	 * above it the bubble is still up when the next roll comes round and the text
	 * never clears at all. That is precisely the state this plugin's headline feature
	 * exists to prevent, and it shipped as the default once already, so the guard
	 * lives here rather than in the range of either slider: both values also arrive
	 * from a hand-edited {@code settings.properties} and from a profile synced off
	 * another install, and neither {@code @Range} can see the other's value.
	 *
	 * <p>One tick of silence is the least it can subtract and still be honest, so
	 * that is what it subtracts; the shipped defaults are nowhere near the clamp
	 * (8 of 100). {@link #MIN_ROLL_INTERVAL_TICKS} is 10, so the clamped value can
	 * never fall below {@link #MIN_DWELL_TICKS} — {@code CitizenChatterTest} asserts
	 * that relationship rather than leaving it as a comment.
	 *
	 * @return a dwell inside {@link #MIN_DWELL_TICKS} .. {@link #MAX_DWELL_TICKS}
	 * that is also strictly less than {@link #effectiveIntervalTicks(int)} of
	 * {@code requestedInterval}
	 */
	static int effectiveDwellTicks(int requestedDwell, int requestedInterval)
	{
		int interval = effectiveIntervalTicks(requestedInterval);
		int dwell = clamp(requestedDwell, MIN_DWELL_TICKS, MAX_DWELL_TICKS);
		return Math.min(dwell, interval - 1);
	}

	/**
	 * Ticks between a conversation's lines, scaled by the user's chatter dial.
	 *
	 * <p>A script is authored at the default interval. A user who has asked for
	 * chatter twice as often gets the script at twice the pace, and one who asked for
	 * half as often gets it at half — the dial means "how chatty is this place", and
	 * a protest that ignored it would be the one thing on screen the user could not
	 * slow down. The interval goes through {@link #effectiveIntervalTicks} first, so
	 * a hand-edited profile cannot reach a zero; the floor of
	 * {@link ConversationDefinition#MIN_EVERY_TICKS} keeps a line readable at the
	 * chattiest end.
	 *
	 * @param everyTicks        the conversation's own cadence, already 3..100
	 * @param requestedInterval whatever the config holds for the remark interval
	 * @return {@code max(3, round(everyTicks * interval / 100))}
	 */
	static int conversationStepTicks(int everyTicks, int requestedInterval)
	{
		int interval = effectiveIntervalTicks(requestedInterval);
		int scaled = Math.round((float) everyTicks * interval / DEFAULT_ROLL_INTERVAL_TICKS);
		return Math.max(ConversationDefinition.MIN_EVERY_TICKS, scaled);
	}

	/**
	 * How long a conversation line stays up: the user's dwell, but never more than
	 * two slots, so a fast script shows at most the line just said and the one
	 * before it rather than a stack of the whole exchange.
	 *
	 * @param dwell the dwell from {@link #effectiveDwellTicks}
	 * @param step  the slot length from {@link #conversationStepTicks}
	 */
	static int conversationDwellTicks(int dwell, int step)
	{
		return Math.min(dwell, 2 * step);
	}

	/**
	 * Which line of a script is up at a chatter tick:
	 * {@code floorMod(tick / step - 1, n)}.
	 *
	 * <p>A pure function of the tick, and that is the design rather than a
	 * convenience. A stored cursor would have to be advanced by somebody, and every
	 * reason a line can be skipped — a mute, a despawn, a full cap, a speaker out of
	 * range — would be a reason for that cursor to drift; this cannot drift.
	 *
	 * <p><b>The {@code - 1} is what makes a script start at its beginning.</b>
	 * {@link #onGameTick} advances the clock before it does anything else, so the
	 * first tick after a {@link #reset} is tick 1 and the first slot to begin is the
	 * one on tick {@code step} — slot 1, not slot 0. Without the offset that slot
	 * said line 1, and every login opened every conversation on its second line: the
	 * reply before the question. The clock itself is left alone, because the random
	 * remarks are timed off it too and their cadence was never wrong.
	 */
	static int lineIndexAt(int tick, int step, int lines)
	{
		return Math.floorMod(Math.floorDiv(tick, step) - 1, lines);
	}

	private static void silence(List<LivelyEntity> entities)
	{
		for (int i = 0; i < entities.size(); i++)
		{
			CitizenRemarks remarks = entities.get(i).getRemarks();
			if (remarks != null)
			{
				remarks.clear();
			}
		}
	}

	/**
	 * {@code @Range} only constrains the slider. The value also arrives from a
	 * hand-edited {@code settings.properties} and from a profile synced off another
	 * install, so the clamp lives here where every read goes through it — the same
	 * reasoning as {@link RenderPolicy#clampCullRadius(int)}.
	 */
	private static int clamp(int requested, int min, int max)
	{
		return Math.max(min, Math.min(max, requested));
	}
}
