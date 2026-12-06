package com.matthewmariner.livelycities;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.coords.WorldPoint;

/**
 * The water a queue conversation is queueing for, and what its people say when
 * the player uses that water without queueing: a conversation's optional
 * {@code waterQueue} block.
 *
 * <pre>
 * "waterQueue": {
 *   "objectId": 24004,
 *   "footprintBL": {"x": 2947, "y": 3382, "plane": 0},
 *   "footprintTR": {"x": 2948, "y": 3383, "plane": 0},
 *   "complaints": ["Oi! There's a queue!", ...],
 *   "repeatComplaints": ["Again?! Unbelievable.", ...]
 * }
 * </pre>
 *
 * <p><b>The footprint is what the plugin reacts to; the object id is not.</b>
 * Detection is by the player's own inventory and tile (see {@link WaterFills} and
 * {@link QueueComplaints}): a fill counts when the player stands on the footprint's
 * plane within {@link #GATE_TILES} of it. The object id is carried so that the
 * block says which real object the footprint is, and so that the shipped-data lint
 * can hold it to {@code docs/SET-PIECE-CHECK.md}; nothing at runtime looks a game
 * object up, and nothing touches one.
 *
 * <p><b>Validation degrades, never throws</b>, the same way the rest of
 * {@link ConversationDefinition} does: a malformed block is dropped with a warn and
 * the conversation keeps running without it. Malformed means anything that would
 * make the queue react somewhere it should not, or have nothing to say: a missing or
 * non-positive object id, a corner that is not three whole numbers, corners on two
 * planes, corners the wrong way round, a footprint wider than
 * {@link #MAX_FOOTPRINT_SPAN} tiles, or a list of lines left empty once the blank
 * ones are dropped. Length and tone are the lint's business, not the loader's, for
 * the reason the conversation lines' are.
 */
@Slf4j
final class WaterQueue
{
	/**
	 * How close the player has to be to the footprint for a fill to count: one tile,
	 * Chebyshev, on the footprint's plane — standing on the water's edge, straight or
	 * diagonal.
	 *
	 * <p>One and not two because of Varrock. The square's fountain is four 2x2 pieces
	 * and the queue stands at the south-west one; at two tiles a player filling from
	 * the north-west piece, standing on the walkway between them, is two from the
	 * south-west piece too and would set that queue off for water it is not queueing
	 * for. At one, every tile a player can fill from another piece is at least two
	 * from this one.
	 */
	static final int GATE_TILES = 1;

	/**
	 * The widest footprint the loader accepts, in tiles a side. Every shipped source
	 * is 2x2 or smaller; four leaves room for a bigger fountain, while a corner typed
	 * wrong — which could otherwise make a whole street count as "at the well" — is
	 * refused.
	 */
	static final int MAX_FOOTPRINT_SPAN = 4;

	private final int objectId;
	private final int plane;
	private final int minX;
	private final int minY;
	private final int maxX;
	private final int maxY;
	private final List<String> complaints;
	private final List<String> repeatComplaints;

	/**
	 * Takes values that are already valid; {@link #read} is what validates. Package
	 * visible so a test can build one without writing JSON.
	 */
	WaterQueue(int objectId, WorldPoint bottomLeft, WorldPoint topRight,
		List<String> complaints, List<String> repeatComplaints)
	{
		this.objectId = objectId;
		this.plane = bottomLeft.getPlane();
		this.minX = bottomLeft.getX();
		this.minY = bottomLeft.getY();
		this.maxX = topRight.getX();
		this.maxY = topRight.getY();
		this.complaints = Collections.unmodifiableList(new ArrayList<>(complaints));
		this.repeatComplaints = Collections.unmodifiableList(new ArrayList<>(repeatComplaints));
	}

	/** @return the real object the footprint is, for the docs and the lint */
	int getObjectId()
	{
		return objectId;
	}

	WorldPoint getBottomLeft()
	{
		return new WorldPoint(minX, minY, plane);
	}

	WorldPoint getTopRight()
	{
		return new WorldPoint(maxX, maxY, plane);
	}

	/** @return what is said the first time, never empty */
	List<String> getComplaints()
	{
		return complaints;
	}

	/** @return what is said when it happens again soon after, never empty */
	List<String> getRepeatComplaints()
	{
		return repeatComplaints;
	}

	/**
	 * Chebyshev distance from a tile to the nearest tile of the footprint: 0 on it,
	 * 1 on its edge, diagonals included. Ignores the plane, like
	 * {@link RenderPolicy#tileDistance}; {@link #reaches} is what asks it.
	 */
	int distanceTo(WorldPoint tile)
	{
		int dx = Math.max(0, Math.max(minX - tile.getX(), tile.getX() - maxX));
		int dy = Math.max(0, Math.max(minY - tile.getY(), tile.getY() - maxY));
		return Math.max(dx, dy);
	}

	/**
	 * Whether a player on this tile is using this water: same plane, and within
	 * {@link #GATE_TILES} of the footprint.
	 */
	boolean reaches(WorldPoint player)
	{
		return player.getPlane() == plane && distanceTo(player) <= GATE_TILES;
	}

	/**
	 * Reads a conversation's {@code waterQueue} value.
	 *
	 * @param element        the value, or {@code null} for a conversation without one
	 * @param conversationId for log lines
	 * @param regionId       for log lines
	 * @return the block, or {@code null} if there is none or it is malformed (warned);
	 * never throws
	 */
	@Nullable
	static WaterQueue read(@Nullable JsonElement element, String conversationId, int regionId)
	{
		if (element == null || element.isJsonNull())
		{
			return null;
		}

		if (!element.isJsonObject())
		{
			reject(regionId, conversationId, "is not an object");
			return null;
		}
		JsonObject object = element.getAsJsonObject();

		Integer objectId = whole(object.get("objectId"));
		if (objectId == null || objectId <= 0)
		{
			reject(regionId, conversationId, "has no positive whole objectId");
			return null;
		}

		WorldPoint bottomLeft = tile(object.get("footprintBL"));
		WorldPoint topRight = tile(object.get("footprintTR"));
		if (bottomLeft == null || topRight == null)
		{
			reject(regionId, conversationId, "needs footprintBL and footprintTR, each whole x, y and plane");
			return null;
		}
		if (bottomLeft.getPlane() != topRight.getPlane()
			|| bottomLeft.getPlane() < 0 || bottomLeft.getPlane() > 3)
		{
			reject(regionId, conversationId, "has its corners on planes " + bottomLeft.getPlane()
				+ " and " + topRight.getPlane() + ", which must be one plane, 0 to 3");
			return null;
		}
		int width = topRight.getX() - bottomLeft.getX() + 1;
		int height = topRight.getY() - bottomLeft.getY() + 1;
		if (width < 1 || height < 1)
		{
			reject(regionId, conversationId, "has footprintTR south or west of footprintBL");
			return null;
		}
		if (width > MAX_FOOTPRINT_SPAN || height > MAX_FOOTPRINT_SPAN)
		{
			reject(regionId, conversationId, "has a " + width + "x" + height
				+ " footprint, over " + MAX_FOOTPRINT_SPAN + " tiles a side");
			return null;
		}

		List<String> complaints = lines(object.get("complaints"), "complaints", conversationId, regionId);
		List<String> repeats = lines(object.get("repeatComplaints"), "repeatComplaints", conversationId, regionId);
		if (complaints.isEmpty() || repeats.isEmpty())
		{
			reject(regionId, conversationId, "needs at least one usable line in both complaints and repeatComplaints");
			return null;
		}

		return new WaterQueue(objectId, bottomLeft, topRight, complaints, repeats);
	}

	private static void reject(int regionId, String conversationId, String why)
	{
		log.warn("region {}: conversation '{}' waterQueue {}, dropped; the conversation keeps running",
			regionId, conversationId, why);
	}

	private static List<String> lines(
		@Nullable JsonElement element, String key, String conversationId, int regionId)
	{
		if (element == null || !element.isJsonArray())
		{
			return Collections.emptyList();
		}

		JsonArray array = element.getAsJsonArray();
		List<String> out = new ArrayList<>(array.size());
		for (int i = 0; i < array.size(); i++)
		{
			JsonElement line = array.get(i);
			String text = line != null && line.isJsonPrimitive() && line.getAsJsonPrimitive().isString()
				? line.getAsString().trim()
				: null;
			if (text == null || text.isEmpty())
			{
				log.warn("region {}: conversation '{}' waterQueue {} line {} has no text, dropped",
					regionId, conversationId, key, i);
				continue;
			}
			out.add(text);
		}
		return out;
	}

	@Nullable
	private static WorldPoint tile(@Nullable JsonElement element)
	{
		if (element == null || !element.isJsonObject())
		{
			return null;
		}
		JsonObject object = element.getAsJsonObject();
		Integer x = whole(object.get("x"));
		Integer y = whole(object.get("y"));
		Integer plane = whole(object.get("plane"));
		return x == null || y == null || plane == null ? null : new WorldPoint(x, y, plane);
	}

	/** @return the value if it is a JSON number with no fraction in int range, else null */
	@Nullable
	private static Integer whole(@Nullable JsonElement element)
	{
		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber())
		{
			return null;
		}
		double value = element.getAsDouble();
		if (value != Math.rint(value) || value < Integer.MIN_VALUE || value > Integer.MAX_VALUE)
		{
			return null;
		}
		return (int) value;
	}

	@Override
	public String toString()
	{
		return "WaterQueue{" + objectId + " at " + minX + ".." + maxX + ", " + minY + ".." + maxY
			+ ", plane " + plane + ", " + complaints.size() + "+" + repeatComplaints.size() + " line(s)}";
	}
}
