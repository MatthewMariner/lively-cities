package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Node;
import net.runelite.api.gameval.InventoryID;

/**
 * An inventory, as far as {@link WaterFills} is concerned: the items in it.
 *
 * <p>{@link #getItems()} is the only thing the plugin asks a container for, so it
 * is the only thing answered; everything else throws, the way {@link StubClient}
 * does, so a later change that starts asking for more fails here first rather than
 * reading a made-up default.
 */
final class FakeItemContainer implements ItemContainer
{
	private final int id;
	private final List<Item> items = new ArrayList<>();

	private FakeItemContainer(int id)
	{
		this.id = id;
	}

	/** An empty inventory. */
	static FakeItemContainer inventory()
	{
		return new FakeItemContainer(InventoryID.INV);
	}

	/** An empty container with another id, such as the bank. */
	static FakeItemContainer container(int id)
	{
		return new FakeItemContainer(id);
	}

	/** Adds {@code count} unstacked items of one id, one slot each. */
	FakeItemContainer with(int itemId, int count)
	{
		for (int i = 0; i < count; i++)
		{
			items.add(new Item(itemId, 1));
		}
		return this;
	}

	/** Adds one stack. */
	FakeItemContainer stack(int itemId, int quantity)
	{
		items.add(new Item(itemId, quantity));
		return this;
	}

	@Override
	public int getId()
	{
		return id;
	}

	@Override
	public Item[] getItems()
	{
		// Padded with empty slots, as the client's are: id -1, quantity 0.
		List<Item> out = new ArrayList<>(items);
		while (out.size() < 28)
		{
			out.add(new Item(-1, 0));
		}
		return out.toArray(new Item[0]);
	}

	@Override
	public Item getItem(int slot)
	{
		throw new UnsupportedOperationException("getItem");
	}

	@Override
	public boolean contains(int itemId)
	{
		throw new UnsupportedOperationException("contains");
	}

	@Override
	public int count(int itemId)
	{
		throw new UnsupportedOperationException("count");
	}

	@Override
	public int size()
	{
		throw new UnsupportedOperationException("size");
	}

	@Override
	public int count()
	{
		throw new UnsupportedOperationException("count");
	}

	@Override
	public int find(int itemId)
	{
		throw new UnsupportedOperationException("find");
	}

	@Override
	public Node getNext()
	{
		throw new UnsupportedOperationException("getNext");
	}

	@Override
	public Node getPrevious()
	{
		throw new UnsupportedOperationException("getPrevious");
	}

	@Override
	public long getHash()
	{
		throw new UnsupportedOperationException("getHash");
	}
}
