package com.matthewmariner.livelycities;

import java.util.Random;
import javax.annotation.Nullable;
import net.runelite.api.Constants;

/**
 * One citizen's authored one-liners, and whichever of them it is saying now.
 *
 * <p>Built and owned by {@link LivelyEntity}, exactly like {@link CitizenWalk}:
 * one per entity that has anything to say, {@code null} for everything else.
 * {@link CitizenChatter} drives it once per game tick and
 * {@code ChatterOverlay} reads it once per frame.
 *
 * <p><b>Why the text lives here and not in the overlay.</b> The predecessor's
 * loudest text bugs were orphaned bubbles and text drifting off its NPC, and both
 * came from the overlay keeping its own list of what to draw and where. This
 * splits the two halves that were conflated:
 * <ul>
 *   <li><b>What is being said</b> has a lifetime in game ticks — a remark stays up
 *       for {@code remarkDwellTicks} — so it is state, and it belongs on the
 *       entity that is saying it. It is cleared by {@link LivelyEntity#despawn()},
 *       which is what makes an orphaned bubble impossible rather than
 *       unlikely: there is no list for a despawned entity to stay in.</li>
 *   <li><b>Where it is drawn</b> is not state at all. The overlay recomputes it
 *       from the object's live position every frame and caches nothing, so text
 *       cannot drift away from the citizen it belongs to — there is nothing for it
 *       to drift from.</li>
 * </ul>
 *
 * <p><b>The randomness is seeded, and not from the clock.</b> Same reasoning as
 * {@link CitizenWalk}: a citizen's remark order is then the same every session, so
 * a street reads as a place rather than as a random generator, and a test can
 * assert something about a thousand ticks. The seed is
 * {@link EntityDefinition#stableHash()} XOR'd with a salt, because the walk
 * already uses the bare hash — two {@link Random}s from one seed would make a
 * citizen's remark rolls line up exactly with its destination rolls forever, which
 * is a correlation nobody asked for and nobody could debug.
 *
 * <p><b>Client-thread-free.</b> Nothing here touches the client.
 */
final class CitizenRemarks
{
	/**
	 * Mixed into the seed so the remark {@link Random} is not the walk
	 * {@link Random} — see the class javadoc. An arbitrary constant; its only
	 * requirement is being non-zero and fixed forever, because changing it changes
	 * every citizen's remark order.
	 */
	private static final long SEED_SALT = 0x5AF31C0FFEEL;

	private final String[] remarks;
	private final Random random;

	/**
	 * The stagger offset, so a crowd does not all roll on the same tick — see
	 * {@link #dueAt(int, int)}. Derived from the identity hash rather than drawn
	 * from {@link #random}, so it does not depend on how many times the citizen has
	 * spoken.
	 */
	private final long spread;

	@Nullable
	private String current;

	/** When the line on screen ends, or the last one ended; 0 before any. */
	private int expiresAtTick;

	/** How long the current line was given, in game ticks. */
	private int dwellTicks;

	/** Whether the current line came from a script rather than from {@link #remarks}. */
	private boolean scripted;

	/** The game cycle the current line was first drawn on, or -1 before that. */
	private int firstDrawnCycle = -1;

	/** Whether this nostalgia figure wants to call out and has not had a free slot yet. */
	private boolean waiting;

	/** The tick of its last remark of its own, or 0 before the first. */
	private int calledAtTick;

	private CitizenRemarks(EntityDefinition definition, String[] remarks)
	{
		this.remarks = remarks;
		this.random = new Random(definition.stableHash() ^ SEED_SALT);
		this.spread = definition.stableHash();
	}

	/**
	 * @return a remark holder, or {@code null} if this entity has nothing to say —
	 * which is most of the dataset. Of the 364 shipped citizens 54 carry remarks,
	 * 278 carry an empty array and 32 carry no {@code remarks} field at all; scenery
	 * never speaks. {@link EntityDefinition} has already flattened all four cases
	 * into "the array is empty".
	 */
	@Nullable
	static CitizenRemarks forDefinition(EntityDefinition definition)
	{
		String[] remarks = definition.getRemarks();
		return remarks.length == 0 ? null : new CitizenRemarks(definition, remarks);
	}

	/**
	 * A holder for a citizen that has no remarks of its own but speaks a line of a
	 * region conversation. {@link #size()} is 0, so the random pass never rolls for
	 * it; {@link #sayLine} is the only way it ever talks.
	 */
	static CitizenRemarks forSpeaker(EntityDefinition definition)
	{
		CitizenRemarks own = forDefinition(definition);
		return own != null ? own : new CitizenRemarks(definition, new String[0]);
	}

	/** @return true while a remark is on screen */
	boolean isTalking()
	{
		return current != null;
	}

	/** @return the remark being said, or {@code null} */
	@Nullable
	String text()
	{
		return current;
	}

	/**
	 * Stops talking now. Called by {@link LivelyEntity#despawn()} and by the hard
	 * off switch, and safe to call when there is nothing to stop. The ticks go too: the
	 * chatter clock may start again from 0 before this citizen is next on screen.
	 */
	void clear()
	{
		current = null;
		expiresAtTick = 0;
		calledAtTick = 0;
		waiting = false;
	}

	/**
	 * Ends a remark that has been up for its dwell.
	 *
	 * @return true if this call ended one
	 */
	boolean expire(int tick)
	{
		if (current != null && tick >= expiresAtTick)
		{
			current = null;
			return true;
		}
		return false;
	}

	/**
	 * Whether this citizen's roll falls on this tick.
	 *
	 * <p>Staggered per citizen rather than synchronised, so a street does not
	 * produce a chorus every {@code interval} ticks and then silence. With the
	 * shipped defaults — a 100-tick (one minute) interval and an 8-tick (4.8 second)
	 * dwell — a synchronised roll would mean every talker in view starting and
	 * stopping in lockstep once a minute, which reads as a script firing rather than
	 * as people talking.
	 *
	 * @param interval the roll interval in game ticks, already through
	 *                 {@link CitizenChatter#effectiveIntervalTicks(int)}, so at least
	 *                 {@link CitizenChatter#MIN_ROLL_INTERVAL_TICKS}
	 */
	boolean dueAt(int tick, int interval)
	{
		return Math.floorMod(tick - spread, interval) == 0;
	}

	/**
	 * Rolls this citizen's own die.
	 *
	 * <p><b>Called for every eligible citizen on its due tick, before the
	 * concurrency cap is applied</b>, so that each citizen consumes exactly one
	 * draw per due tick whatever the crowd around it is doing. Rolling only until
	 * the cap filled would make one citizen's sequence depend on how many other
	 * citizens happened to be nearby, and then no test could pin either.
	 *
	 * @param chancePercent 0..100
	 * @return true if it wants to say something
	 */
	boolean rolls(int chancePercent)
	{
		return random.nextInt(100) < chancePercent;
	}

	/**
	 * Picks a remark and starts its dwell.
	 *
	 * @param tick       the current game tick
	 * @param dwellTicks how long it stays up
	 */
	void say(int tick, int dwellTicks)
	{
		waiting = false;
		calledAtTick = tick;
		start(remarks[random.nextInt(remarks.length)], tick, dwellTicks, false);
	}

	/**
	 * Says a given line — a conversation's — and starts its dwell. Replaces
	 * whatever this citizen was saying: a script line is what the scene is waiting
	 * for, and the random remark it cuts short was only ever ambience. Draws nothing
	 * from the random sequence, so a citizen's own remarks come out in the same
	 * order whether or not it is in a conversation.
	 */
	void sayLine(String line, int tick, int dwellTicks)
	{
		start(line, tick, dwellTicks, true);
	}

	private void start(String line, int tick, int dwell, boolean fromScript)
	{
		current = line;
		expiresAtTick = tick + dwell;
		dwellTicks = dwell;
		scripted = fromScript;
		firstDrawnCycle = -1;
	}

	/** Asks for the next free slot, and keeps asking until {@link #say} or {@link #clear}. */
	void await()
	{
		waiting = true;
	}

	boolean isWaiting()
	{
		return waiting;
	}

	/** @return the tick of its last remark of its own, or 0 if it has made none */
	int calledAt()
	{
		return calledAtTick;
	}

	/** @return whether it has been silent for at least a tick since its last line ended */
	boolean hasPaused(int tick)
	{
		return tick > expiresAtTick;
	}

	/** @return whether the line on screen is a conversation's rather than one of its own */
	boolean isScripted()
	{
		return scripted;
	}

	/** @return how long the line on screen was given, in the client's 20ms game cycles */
	int dwellCycles()
	{
		return dwellTicks * Constants.GAME_TICK_LENGTH / Constants.CLIENT_TICK_LENGTH;
	}

	/**
	 * How long the line on screen has been drawn, in game cycles, counted from the first
	 * frame that asked. The chatter clock is far too coarse to animate text with, and
	 * this class is client-free, so the overlay brings the time with it.
	 */
	int cyclesShown(int gameCycle)
	{
		if (firstDrawnCycle < 0)
		{
			firstDrawnCycle = gameCycle;
		}
		return Math.max(0, gameCycle - firstDrawnCycle);
	}

	/**
	 * @return how many different things this citizen can say at random; 0 for a
	 * conversation speaker with no remarks of its own
	 */
	int size()
	{
		return remarks.length;
	}
}
