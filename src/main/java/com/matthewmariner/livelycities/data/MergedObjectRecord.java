package com.matthewmariner.livelycities.data;

import com.google.gson.annotations.SerializedName;

/**
 * Wire shape of an entry in {@code mergedObjects} — an extra model merged into
 * the entity's own, optionally pre-rotated in 90 degree counter-clockwise steps.
 */
public class MergedObjectRecord
{
	@SerializedName("objectID")
	public Integer objectId;

	public Integer count90CCWRotations;

	/**
	 * This part's own recolour, applied to it before it is merged: a party hat is one
	 * white model that the game paints six ways, and the figure's palette cannot say
	 * which. Two arrays of one length, like the record's {@code modelRecolor*}.
	 */
	public int[] recolorFind;
	public int[] recolorReplace;
}
