package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.coords.WorldPoint;

/**
 * A water queue noticing the player use its water without queueing, and saying so.
 *
 * <p>{@link WaterFills} says a fill happened; this decides whether it was at a
 * queue's water ({@link WaterQueue#reaches}) and, if so, who grumbles. The
 * front-most member who may speak — nearest the water — says a complaint at once,
 * and if a second member may speak, the next one along says a different complaint
 * {@link #SECOND_LINE_DELAY_TICKS} ticks later. A queue that has complained ignores
 * fills for {@link #COOLDOWN_TICKS}, so a player filling twenty buckets hears one
 * round and not twenty; a fill after that but within {@link #REPEAT_WINDOW_TICKS} of
 * the last round opens with one of the queue's {@code repeatComplaints}. No line is
 * said twice running at one queue while the queue has another to say.
 *
 * <p><b>Every line goes through {@link CitizenChatter#sayNow}</b>, so it answers to
 * every switch a conversation line does — the hard off switch, the per-citizen mute
 * and hide, the crowd density, the city checkboxes, and the chatter radius — and is
 * drawn by {@link ChatterOverlay} in the chatter colour, with its marker. If nobody
 * in the queue may speak, nothing is said and nothing is remembered: the queue did
 * not notice, so the next fill is a first offence and not a repeat.
 *
 * <p><b>Its own clock.</b> Counted in game ticks by {@link #onGameTick}, and not the
 * chatter's, because the chatter's restarts on every loading screen and a player
 * who fills, walks to the bank across a region border and comes back has not been
 * forgiven by the walk.
 */
@Slf4j
final class QueueComplaints
{
	/** Ticks from a queue's first complaint before it reacts to another fill: 30 seconds. */
	static final int COOLDOWN_TICKS = 50;

	/** Ticks after a complaint inside which the next one opens with a repeat: 5 minutes. */
	static final int REPEAT_WINDOW_TICKS = 500;

	/** Ticks between the first complaint and the second member's. */
	static final int SECOND_LINE_DELAY_TICKS = 3;

	/** What one queue remembers, keyed by {@link Conversation#thinningHash()}. */
	private static final class Memory
	{
		int complainedAt;
		final List<String> lastSaid = new ArrayList<>(2);
	}

	/** A second complaint waiting for its tick. */
	private static final class Pending
	{
		final Conversation queue;
		final LivelyEntity first;
		final String text;
		final int dueAt;

		Pending(Conversation queue, LivelyEntity first, String text, int dueAt)
		{
			this.queue = queue;
			this.first = first;
			this.text = text;
			this.dueAt = dueAt;
		}
	}

	private final CitizenChatter chatter;
	private final Random random;
	private final Map<Long, Memory> memories = new HashMap<>();
	private final List<Pending> pending = new ArrayList<>();
	private final List<Conversation> queues = new ArrayList<>();
	private int clock;

	QueueComplaints(CitizenChatter chatter, Random random)
	{
		this.chatter = chatter;
		this.random = random;
	}

	/**
	 * The player has just filled something with water. Reacts at every water queue in
	 * scope whose footprint the player is at; does nothing anywhere else.
	 *
	 * @param inScope        the scene's in-scope entities, whose conversations are the
	 *                       queues that could be watching
	 * @param playerLocation the local player's tile
	 * @return how many queues said something
	 */
	int onFill(List<LivelyEntity> inScope, WorldPoint playerLocation)
	{
		queues.clear();
		for (int i = 0; i < inScope.size(); i++)
		{
			List<Conversation> parts = inScope.get(i).getConversations();
			for (int c = 0; c < parts.size(); c++)
			{
				Conversation conversation = parts.get(c);
				WaterQueue water = conversation.getDefinition().getWaterQueue();
				if (water != null && water.reaches(playerLocation) && !queues.contains(conversation))
				{
					queues.add(conversation);
				}
			}
		}

		int reacted = 0;
		for (int i = 0; i < queues.size(); i++)
		{
			if (complain(queues.get(i), playerLocation))
			{
				reacted++;
			}
		}
		queues.clear();
		return reacted;
	}

	/**
	 * One game tick: advances the clock and says any second complaint that is due.
	 * Called from {@link EntityScene#onGameTick} after the chatter pass, so a
	 * complaint due on a conversation's slot is the line left showing.
	 */
	void onGameTick(WorldPoint playerLocation)
	{
		clock++;
		for (Iterator<Pending> it = pending.iterator(); it.hasNext(); )
		{
			Pending next = it.next();
			if (next.dueAt > clock)
			{
				continue;
			}
			it.remove();

			List<LivelyEntity> members = speakers(next.queue, next.first, playerLocation);
			if (members.isEmpty())
			{
				continue;
			}
			if (chatter.sayNow(members.get(0), next.text, playerLocation))
			{
				memory(next.queue).lastSaid.add(next.text);
			}
		}
	}

	/** Drops any second complaint not yet said; the scene is being replaced. */
	void dropPending()
	{
		pending.clear();
	}

	/** Forgets everything, for a plugin shutdown. */
	void reset()
	{
		pending.clear();
		memories.clear();
		queues.clear();
		clock = 0;
	}

	/** @return this class's clock, for tests */
	int getClock()
	{
		return clock;
	}

	private boolean complain(Conversation queue, WorldPoint playerLocation)
	{
		Memory memory = memories.get(queue.thinningHash());
		if (memory != null && clock - memory.complainedAt < COOLDOWN_TICKS)
		{
			return false;
		}

		List<LivelyEntity> members = speakers(queue, null, playerLocation);
		if (members.isEmpty())
		{
			return false;
		}

		WaterQueue water = queue.getDefinition().getWaterQueue();
		boolean repeat = memory != null && clock - memory.complainedAt < REPEAT_WINDOW_TICKS;
		List<String> avoid = memory == null ? new ArrayList<>() : new ArrayList<>(memory.lastSaid);

		String first = pick(repeat ? water.getRepeatComplaints() : water.getComplaints(), avoid);
		LivelyEntity front = members.get(0);
		if (!chatter.sayNow(front, first, playerLocation))
		{
			return false;
		}

		if (memory == null)
		{
			memory = memory(queue);
		}
		memory.complainedAt = clock;
		memory.lastSaid.clear();
		memory.lastSaid.add(first);

		if (members.size() > 1)
		{
			avoid.add(first);
			pending.add(new Pending(queue, front, pick(water.getComplaints(), avoid),
				clock + SECOND_LINE_DELAY_TICKS));
		}

		log.debug("queue '{}' complained at tick {}{}", queue.getDefinition().getId(), clock,
			repeat ? " (again)" : "");
		return true;
	}

	private Memory memory(Conversation queue)
	{
		return memories.computeIfAbsent(queue.thinningHash(), key -> new Memory());
	}

	/**
	 * The queue's members who may speak now, front-most first: nearest the water, and
	 * in the order the script names them where two are as near.
	 */
	private List<LivelyEntity> speakers(Conversation queue, @Nullable LivelyEntity except, WorldPoint playerLocation)
	{
		WaterQueue water = queue.getDefinition().getWaterQueue();
		List<LivelyEntity> out = new ArrayList<>();
		for (int i = 0; i < queue.size(); i++)
		{
			LivelyEntity speaker = queue.speakerOf(i);
			if (speaker == null || speaker == except || out.contains(speaker))
			{
				continue;
			}
			if (chatter.maySpeak(speaker, playerLocation))
			{
				out.add(speaker);
			}
		}
		out.sort(Comparator.comparingInt(e -> water.distanceTo(e.currentTile())));
		return out;
	}

	/** A line from the pool that is not in {@code avoid}, or any line if every one is. */
	private String pick(List<String> pool, List<String> avoid)
	{
		List<String> fresh = new ArrayList<>(pool.size());
		for (String line : pool)
		{
			if (!avoid.contains(line))
			{
				fresh.add(line);
			}
		}
		List<String> from = fresh.isEmpty() ? pool : fresh;
		return from.get(random.nextInt(from.size()));
	}
}
