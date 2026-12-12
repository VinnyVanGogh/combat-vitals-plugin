package com.vinnyvangogh.combatvitals;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** What the inventory pillar's number and hover say while a production skill is at work. */
@AllArgsConstructor
public enum PillarTextMode
{
	MADE("Made count"),
	INVENTORY("Inventory free");

	@Getter
	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
