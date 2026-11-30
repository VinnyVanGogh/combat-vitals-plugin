package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;
import net.runelite.client.config.ConfigItem;
import org.junit.Test;

/** The per-timer switches of the buff timers panel. */
public class BuffToggleTest
{
	/** A config whose boolean settings are on only for the keys given; everything else is off. */
	private static CombatVitalsConfig config(String... on)
	{
		final Set<String> keys = new HashSet<>();
		for (String key : on)
		{
			keys.add(key);
		}
		return (CombatVitalsConfig) Proxy.newProxyInstance(CombatVitalsConfig.class.getClassLoader(),
			new Class<?>[] {CombatVitalsConfig.class}, (proxy, method, args) ->
			{
				final ConfigItem item = method.getAnnotation(ConfigItem.class);
				if (item != null && method.getReturnType() == boolean.class)
				{
					return keys.contains(item.keyName());
				}
				return null;
			});
	}

	@Test
	public void everySwitchReadsItsOwnSetting()
	{
		for (BuffToggle toggle : BuffToggle.values())
		{
			final CombatVitalsConfig only = config(toggle.key());
			for (BuffToggle other : BuffToggle.values())
			{
				assertEquals(toggle + " vs " + other, other == toggle, other.on(only));
			}
		}
	}

	@Test
	public void everySwitchKeyIsARealSettingWithADefaultOfOn()
	{
		final Set<String> real = new HashSet<>();
		for (Method method : CombatVitalsConfig.class.getMethods())
		{
			final ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (item != null && method.getReturnType() == boolean.class && item.keyName().startsWith("buffShow"))
			{
				real.add(item.keyName());
				assertTrue(item.keyName() + " defaults on, as the stock plugin's does", defaultOf(method));
			}
		}
		final Set<String> toggles = new HashSet<>();
		for (BuffToggle toggle : BuffToggle.values())
		{
			assertTrue(toggle.key(), toggles.add(toggle.key()));
		}
		assertEquals(real, toggles);
	}

	private static final CombatVitalsConfig NEW_PROFILE = new CombatVitalsConfig()
	{
	};

	private static boolean defaultOf(Method method)
	{
		try
		{
			return (Boolean) method.invoke(NEW_PROFILE);
		}
		catch (ReflectiveOperationException e)
		{
			throw new AssertionError(e);
		}
	}

	@Test
	public void everyTimerHasASwitchExceptSmellingSalts()
	{
		for (BuffTimer timer : BuffTimer.values())
		{
			if (timer == BuffTimer.SMELLING_SALTS)
			{
				assertNull(BuffToggle.of(timer));
			}
			else
			{
				assertNotNull(timer.name(), BuffToggle.of(timer));
			}
		}
	}

	@Test
	public void familiesShareOneSwitch()
	{
		assertEquals(BuffToggle.FREEZES, BuffToggle.of(BuffTimer.BIND));
		assertEquals(BuffToggle.FREEZES, BuffToggle.of(BuffTimer.ICE_BARRAGE));
		assertEquals(BuffToggle.DIVINE, BuffToggle.of(BuffTimer.DIVINE_BATTLEMAGE));
		assertEquals(BuffToggle.ANTIPOISON, BuffToggle.of(BuffTimer.ANTIVENOM));
		assertEquals(BuffToggle.TELEPORTS, BuffToggle.of(BuffTimer.MINIGAME_TELEPORT));
	}

	@Test
	public void theMasterSwitchOverridesEverySwitch()
	{
		final String[] all = new String[BuffToggle.values().length];
		for (BuffToggle toggle : BuffToggle.values())
		{
			all[toggle.ordinal()] = toggle.key();
		}
		final CombatVitalsConfig masterOff = config(all);
		for (BuffTimer timer : BuffTimer.values())
		{
			assertFalse(timer.name(), BuffToggle.shown(masterOff, timer));
		}
	}

	@Test
	public void aTimerShowsOnlyWhenMasterAndItsOwnSwitchAreOn()
	{
		final CombatVitalsConfig stamina = config("buffTimers", "buffShowStamina");
		assertTrue(BuffToggle.shown(stamina, BuffTimer.STAMINA));
		assertFalse(BuffToggle.shown(stamina, BuffTimer.OVERLOAD));
		assertFalse(BuffToggle.shown(stamina, BuffTimer.ICE_BARRAGE));
		// No switch of its own: follows the master switch alone.
		assertTrue(BuffToggle.shown(stamina, BuffTimer.SMELLING_SALTS));
	}
}
