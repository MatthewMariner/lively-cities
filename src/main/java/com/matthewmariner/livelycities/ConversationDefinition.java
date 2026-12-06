package com.matthewmariner.livelycities;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;

/**
 * One scripted exchange from a region file's {@code conversations} array: an
 * ordered list of lines, each said by a named citizen of the same file, one line
 * every {@link #getEveryTicks()} ticks.
 *
 * <pre>
 * "conversations": [
 *   { "id": "fal-protest", "everyTicks": 6,
 *     "lines": [ {"speaker": "&lt;uuid of a citizen in this file&gt;", "text": "Jagex pls."} ] }
 * ]
 * </pre>
 *
 * <p>One mechanism serves every set piece that needs people to say things in
 * order: a queue's banter, a couple's chat on a walk, and a protest whose lines are
 * dealt round-robin across the crowd so it works through its list in order.
 * {@link CitizenChatter} is what decides which line is up on a given tick; this is
 * only the validated script.
 *
 * <p>A queue's conversation may also carry a {@code waterQueue} block naming the
 * water it queues for and what its speakers say when the player uses that water
 * without queueing; see {@link WaterQueue}, which reads it, and
 * {@link QueueComplaints}, which says it. A malformed block is dropped with a warn
 * and costs the conversation nothing.
 *
 * <p><b>Validation degrades, never throws</b>, in the same spirit as
 * {@link EntityDefinition#fromRecord}: a line whose speaker is not a citizen of the
 * same file, or whose text is blank, is dropped with a warn; an {@code everyTicks}
 * that is not a whole number ({@code 6.5}) is <b>rounded</b> to the nearest tick,
 * halves up as {@link Math#round(double)} does, with a warn — it used to be
 * truncated without one, so {@code 6.9} quietly ran at 6 — and the result is then
 * clamped into {@link #MIN_EVERY_TICKS}..{@link #MAX_EVERY_TICKS}; a conversation
 * left with no usable line is dropped with a warn. Nothing a conversation does wrong
 * costs a citizen its place in the scene — the citizens are read first and do not
 * depend on any of this.
 */
@Slf4j
public final class ConversationDefinition
{
	/**
	 * The fastest a script may advance: one line every 3 ticks, 1.8 seconds. Below
	 * that the bubble is replaced before the shortest line can be read.
	 */
	static final int MIN_EVERY_TICKS = 3;

	/**
	 * The slowest: one line a minute, which is already the cadence of the random
	 * remarks. A script slower than that is not a conversation any more.
	 */
	static final int MAX_EVERY_TICKS = 100;

	/**
	 * Used when a conversation gives no {@code everyTicks}: 8, the default remark
	 * dwell, so at the default settings each line comes down as the next goes up.
	 */
	static final int DEFAULT_EVERY_TICKS = 8;

	/** One line of the script. */
	public static final class Line
	{
		private final UUID speaker;
		private final String text;

		Line(UUID speaker, String text)
		{
			this.speaker = speaker;
			this.text = text;
		}

		/** @return the uuid of the citizen, in the same file, who says it */
		public UUID getSpeaker()
		{
			return speaker;
		}

		/** @return the text, trimmed and never blank */
		public String getText()
		{
			return text;
		}
	}

	private final String id;
	private final int everyTicks;
	private final List<Line> lines;

	@Nullable
	private final WaterQueue waterQueue;

	/**
	 * Takes values that are already valid; {@link #readAll} is what validates. Package
	 * visible so a test can build a script without writing JSON.
	 */
	ConversationDefinition(String id, int everyTicks, List<Line> lines)
	{
		this(id, everyTicks, lines, null);
	}

	/** The same, for a queue that complains: see {@link WaterQueue}. */
	ConversationDefinition(String id, int everyTicks, List<Line> lines, @Nullable WaterQueue waterQueue)
	{
		this.id = id;
		this.everyTicks = everyTicks;
		this.lines = Collections.unmodifiableList(new ArrayList<>(lines));
		this.waterQueue = waterQueue;
	}

	public String getId()
	{
		return id;
	}

	/** @return ticks between lines at the default chatter interval, 3..100 */
	public int getEveryTicks()
	{
		return everyTicks;
	}

	/** @return the lines in order, never empty */
	public List<Line> getLines()
	{
		return lines;
	}

	/**
	 * @return the water this conversation's speakers queue for and their complaints,
	 * or {@code null} for every conversation that is not a water queue (and for one
	 * whose block was malformed)
	 */
	@Nullable
	WaterQueue getWaterQueue()
	{
		return waterQueue;
	}

	/**
	 * Reads a region file's {@code conversations} array.
	 *
	 * @param element  the array, or {@code null} for a file without one (all of them, today)
	 * @param regionId for log lines
	 * @param entities the file's already-validated entities, which speakers must name
	 * @return the usable conversations, possibly empty; never null, never throws
	 */
	static List<ConversationDefinition> readAll(
		@Nullable JsonElement element, int regionId, List<EntityDefinition> entities)
	{
		if (element == null || element.isJsonNull())
		{
			return Collections.emptyList();
		}

		if (!element.isJsonArray())
		{
			log.warn("region {}: conversations is not an array, ignored", regionId);
			return Collections.emptyList();
		}

		Set<UUID> citizens = new HashSet<>();
		for (EntityDefinition entity : entities)
		{
			if (entity.getType().isCitizen())
			{
				citizens.add(entity.getUuid());
			}
		}

		JsonArray array = element.getAsJsonArray();
		List<ConversationDefinition> out = new ArrayList<>(array.size());
		Map<String, Integer> seenIds = new HashMap<>();
		for (int i = 0; i < array.size(); i++)
		{
			ConversationDefinition conversation;
			try
			{
				conversation = read(array.get(i), i, regionId, citizens);
			}
			catch (RuntimeException e)
			{
				// Belt and braces: every accessor below is type-checked first, so
				// this should be unreachable. A script is ambience; it is never worth
				// a region.
				log.warn("region {}: conversation #{} could not be read, dropped ({})", regionId, i, e.toString());
				continue;
			}

			if (conversation == null)
			{
				continue;
			}

			Integer earlier = seenIds.put(conversation.getId(), i);
			if (earlier != null)
			{
				log.warn("region {}: conversation id '{}' is used by #{} and #{} — keeping both",
					regionId, conversation.getId(), earlier, i);
			}
			out.add(conversation);
		}

		return out;
	}

	@Nullable
	private static ConversationDefinition read(JsonElement element, int index, int regionId, Set<UUID> citizens)
	{
		if (element == null || !element.isJsonObject())
		{
			log.warn("region {}: conversation #{} is not an object, dropped", regionId, index);
			return null;
		}

		JsonObject object = element.getAsJsonObject();

		String id = string(object.get("id"));
		if (id == null || id.trim().isEmpty())
		{
			id = "#" + index;
			log.warn("region {}: conversation #{} has no id", regionId, index);
		}
		else
		{
			id = id.trim();
		}

		int everyTicks = everyTicks(object.get("everyTicks"), id, regionId);

		JsonElement linesElement = object.get("lines");
		if (linesElement == null || !linesElement.isJsonArray())
		{
			log.warn("region {}: conversation '{}' has no lines array, dropped", regionId, id);
			return null;
		}

		JsonArray rawLines = linesElement.getAsJsonArray();
		List<Line> lines = new ArrayList<>(rawLines.size());
		for (int i = 0; i < rawLines.size(); i++)
		{
			Line line = line(rawLines.get(i), i, id, regionId, citizens);
			if (line != null)
			{
				lines.add(line);
			}
		}

		if (lines.isEmpty())
		{
			log.warn("region {}: conversation '{}' has no usable lines, dropped", regionId, id);
			return null;
		}

		// Read last, and only for a conversation that is being kept: a malformed block
		// is dropped on its own and the script runs without it.
		WaterQueue waterQueue = WaterQueue.read(object.get("waterQueue"), id, regionId);

		return new ConversationDefinition(id, everyTicks, lines, waterQueue);
	}

	private static int everyTicks(@Nullable JsonElement element, String id, int regionId)
	{
		if (element == null || element.isJsonNull())
		{
			log.warn("region {}: conversation '{}' has no everyTicks, using {}", regionId, id, DEFAULT_EVERY_TICKS);
			return DEFAULT_EVERY_TICKS;
		}

		double raw;
		try
		{
			if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber())
			{
				throw new NumberFormatException(element.toString());
			}
			raw = element.getAsDouble();
		}
		catch (NumberFormatException | UnsupportedOperationException e)
		{
			log.warn("region {}: conversation '{}' everyTicks '{}' is not a number, using {}",
				regionId, id, element, DEFAULT_EVERY_TICKS);
			return DEFAULT_EVERY_TICKS;
		}

		// Math.round saturates at the long range and the clamp below takes it from
		// there, so neither a fraction nor an absurd magnitude can wrap.
		long rounded = Math.round(raw);
		if (raw != Math.rint(raw))
		{
			log.warn("region {}: conversation '{}' everyTicks {} is not a whole number of ticks, "
				+ "rounded to {}", regionId, id, element, rounded);
		}
		int requested = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, rounded));

		int clamped = Math.max(MIN_EVERY_TICKS, Math.min(MAX_EVERY_TICKS, requested));
		if (clamped != requested)
		{
			log.warn("region {}: conversation '{}' everyTicks {} clamped to {}", regionId, id, requested, clamped);
		}
		return clamped;
	}

	@Nullable
	private static Line line(JsonElement element, int index, String id, int regionId, Set<UUID> citizens)
	{
		if (element == null || !element.isJsonObject())
		{
			log.warn("region {}: conversation '{}' line {} is not an object, dropped", regionId, id, index);
			return null;
		}

		JsonObject object = element.getAsJsonObject();

		String text = string(object.get("text"));
		if (text == null || text.trim().isEmpty())
		{
			log.warn("region {}: conversation '{}' line {} has no text, dropped", regionId, id, index);
			return null;
		}

		String speakerText = string(object.get("speaker"));
		UUID speaker = null;
		if (speakerText != null)
		{
			try
			{
				speaker = UUID.fromString(speakerText.trim());
			}
			catch (IllegalArgumentException e)
			{
				speaker = null;
			}
		}

		if (speaker == null || !citizens.contains(speaker))
		{
			log.warn("region {}: conversation '{}' line {} names speaker '{}', which is not a citizen "
				+ "in this file — dropped", regionId, id, index, speakerText);
			return null;
		}

		return new Line(speaker, text.trim());
	}

	@Nullable
	private static String string(@Nullable JsonElement element)
	{
		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString())
		{
			return null;
		}
		return element.getAsString();
	}

	@Override
	public String toString()
	{
		return "ConversationDefinition{" + id + ", every " + everyTicks + ", " + lines.size() + " line(s)"
			+ (waterQueue == null ? "" : ", " + waterQueue) + "}";
	}
}
