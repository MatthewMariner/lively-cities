package com.matthewmariner.livelycities;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One parsed {@code RegionData/<regionId>.json}: what loaded, and what did not.
 *
 * <p>{@link #getSkippedRecords()} exists so the "fail soft" promise is
 * observable rather than a claim — the log line at load time reports it, and the
 * unit tests assert on it.
 */
public final class RegionDefinition
{
	private final int regionId;
	private final float version;
	private final List<EntityDefinition> entities;
	private final int skippedRecords;
	private final Map<String, CitizenRoute> routes;
	private final List<ConversationDefinition> conversations;

	RegionDefinition(int regionId, float version, List<EntityDefinition> entities, int skippedRecords)
	{
		this(regionId, version, entities, skippedRecords, Collections.emptyMap(), Collections.emptyList());
	}

	RegionDefinition(
		int regionId,
		float version,
		List<EntityDefinition> entities,
		int skippedRecords,
		Map<String, CitizenRoute> routes,
		List<ConversationDefinition> conversations)
	{
		this.regionId = regionId;
		this.version = version;
		this.entities = Collections.unmodifiableList(entities);
		this.skippedRecords = skippedRecords;
		this.routes = Collections.unmodifiableMap(new LinkedHashMap<>(routes));
		this.conversations = Collections.unmodifiableList(conversations);
	}

	public int getRegionId()
	{
		return regionId;
	}

	public float getVersion()
	{
		return version;
	}

	public List<EntityDefinition> getEntities()
	{
		return entities;
	}

	/**
	 * @return the file's scripted exchanges, already validated against
	 * {@link #getEntities()}; empty for every shipped file today
	 */
	public List<ConversationDefinition> getConversations()
	{
		return conversations;
	}

	public int getSkippedRecords()
	{
		return skippedRecords;
	}

	/**
	 * @return the file's usable {@code routes} by id, in file order — the loops its
	 * {@code StrollingCitizen}s walk. A route that did not validate is not here; see
	 * {@code RegionDataLoader}.
	 */
	public Map<String, CitizenRoute> getRoutes()
	{
		return routes;
	}

	public int getEntityCount()
	{
		return entities.size();
	}

	public int getCitizenCount()
	{
		int n = 0;
		for (EntityDefinition e : entities)
		{
			if (e.getType().isCitizen())
			{
				n++;
			}
		}
		return n;
	}

	public int getSceneryCount()
	{
		return entities.size() - getCitizenCount();
	}

	@Override
	public String toString()
	{
		return "RegionDefinition{" + regionId
			+ ", v" + version
			+ ", " + getCitizenCount() + " citizens"
			+ ", " + getSceneryCount() + " scenery"
			+ ", " + skippedRecords + " skipped}";
	}
}
