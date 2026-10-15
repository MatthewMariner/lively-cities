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
 */
final class Conversation
{
	private final ConversationDefinition definition;

	/** The wrapper saying each line, by line index; {@code null} only if it never got built. */
	private final LivelyEntity[] speakers;

	private Conversation(ConversationDefinition definition, LivelyEntity[] speakers)
	{
		this.definition = definition;
		this.speakers = speakers;
	}

	/**
	 * Binds a region's conversations to that region's wrappers.
	 *
	 * @param conversations the region file's validated conversations
	 * @param entities      the wrappers built from that same file's records — the
	 *                      authored ones; an echo is never a speaker
	 * @return the bound conversations, one per definition
	 */
	static List<Conversation> wire(List<ConversationDefinition> conversations, List<LivelyEntity> entities)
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
			Conversation conversation = new Conversation(definition, speakers);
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
