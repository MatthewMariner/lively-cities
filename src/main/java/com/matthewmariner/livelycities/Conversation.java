package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

/**
 * A {@link ConversationDefinition} bound to the wrappers that speak it.
 *
 * <p>Built once per region build by {@link #wire}, which also hands each speaker a
 * reference back to it ({@link LivelyEntity#joinConversation}). That back-reference
 * is how {@link CitizenChatter} finds the conversations to run without the scene
 * keeping a second in-scope list: a conversation is considered on a tick exactly
 * when one of its speakers is in the entity list the chatter is handed, and it is
 * evicted, rebuilt and torn down with its speakers because nothing else holds it.
 *
 * <p><b>No cursor.</b> Which line is up is a pure function of the chatter tick — see
 * {@link CitizenChatter#lineIndexAt} — so there is nothing here that a skipped line,
 * a mute, a despawn or a scene reload could put out of step.
 *
 * <p><b>One crowd-density verdict for the whole cast.</b> {@link #thinningHash()} is
 * what every speaker hands {@link CrowdDensity} instead of its own uuid hash, so
 * Normal and Sparse keep a conversation or drop it, never half of it. Thinned per
 * figure, the dial left a strolling couple walking a loop with one partner, a pump
 * queue with gaps in it, and replies to questions nobody had asked: the script keeps
 * time and skips the absent speakers, so what was left was the other half of a
 * dialogue. See {@link LivelyEntity#thinningHash()}.
 */
final class Conversation
{
	private final ConversationDefinition definition;

	/** See {@link #thinningHashOf}; the same for every speaker, and for every build. */
	private final long thinningHash;

	/** The wrapper saying each line, by line index; {@code null} only if it never got built. */
	private final LivelyEntity[] speakers;

	private Conversation(ConversationDefinition definition, long thinningHash, LivelyEntity[] speakers)
	{
		this.definition = definition;
		this.thinningHash = thinningHash;
		this.speakers = speakers;
	}

	/**
	 * Binds a region's conversations to that region's wrappers.
	 *
	 * @param fileRegionId  the region file the conversations were read from, which
	 *                      with a conversation's id is what names it for thinning
	 * @param conversations the region file's validated conversations
	 * @param entities      the wrappers built from that same file's records — the
	 *                      authored ones; an echo is never a speaker
	 * @return the bound conversations, one per definition
	 */
	static List<Conversation> wire(
		int fileRegionId, List<ConversationDefinition> conversations, List<LivelyEntity> entities)
	{
		if (conversations.isEmpty())
		{
			return Collections.emptyList();
		}

		Map<UUID, LivelyEntity> byUuid = new HashMap<>();
		for (LivelyEntity entity : entities)
		{
			// First wins, the same tie-break a duplicate uuid gets everywhere else:
			// the loader warns about the duplicate and keeps both.
			byUuid.putIfAbsent(entity.getDefinition().getUuid(), entity);
		}

		List<Conversation> out = new ArrayList<>(conversations.size());
		for (ConversationDefinition definition : conversations)
		{
			List<ConversationDefinition.Line> lines = definition.getLines();
			LivelyEntity[] speakers = new LivelyEntity[lines.size()];
			Conversation conversation = new Conversation(
				definition, thinningHashOf(fileRegionId, definition.getId()), speakers);
			for (int i = 0; i < speakers.length; i++)
			{
				LivelyEntity speaker = byUuid.get(lines.get(i).getSpeaker());
				speakers[i] = speaker;
				if (speaker != null)
				{
					speaker.joinConversation(conversation);
				}
			}
			out.add(conversation);
		}
		return out;
	}

	ConversationDefinition getDefinition()
	{
		return definition;
	}

	/** @return the value every speaker of this conversation is thinned by */
	long thinningHash()
	{
		return thinningHash;
	}

	/**
	 * The crowd-density key for a conversation: its region file and its id, which
	 * {@code ShippedConversationLintTest} keeps unique within a file.
	 *
	 * <p>Stable across sessions and versions for the same reason
	 * {@link EntityDefinition#stableHash()} is: {@link String#hashCode()} is specified
	 * by the language rather than left to the JVM, and the mixer is the one the uuid
	 * hash uses. A conversation therefore survives Sparse on every login or on none,
	 * and turning the dial up still only ever adds people, because the levels compare
	 * this one bucket against a rising threshold exactly as they do a uuid's.
	 */
	static long thinningHashOf(int fileRegionId, String conversationId)
	{
		return EntityDefinition.mix(((long) fileRegionId << 32) ^ (conversationId.hashCode() & 0xFFFFFFFFL));
	}

	int size()
	{
		return speakers.length;
	}

	@Nullable
	LivelyEntity speakerOf(int line)
	{
		return speakers[line];
	}

	String textOf(int line)
	{
		return definition.getLines().get(line).getText();
	}
}
