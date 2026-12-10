package com.vinnyvangogh.combatvitals;

import lombok.AllArgsConstructor;
import net.runelite.client.config.Notification;
import net.runelite.client.config.NotificationSound;
import net.runelite.client.config.RuneLiteConfig;

/** One activity alert's settings: its notification, sound, volume and repeat. */
@AllArgsConstructor
final class AlertSettings
{
	final Notification notification;
	final AlertSound sound;
	final int volume;
	final boolean repeat;

	/**
	 * With "Same for every alert" on, the shared sound, volume and repeat
	 * replace the alert's own; whether the alert is on at all stays its own.
	 */
	static AlertSettings of(CombatVitalsConfig config, ActivityAlerts.Type type)
	{
		boolean event = SkillingEvents.isEvent(type);
		AlertSettings own = own(config, type);
		if (!config.alertSoundShared())
		{
			// One-off events (level-up, bird nest, clue...) never repeat.
			return event ? s(own.notification, own.sound, own.volume, false) : own;
		}
		return s(own.notification, config.alertSoundAll(), config.alertVolumeAll(), !event && config.alertRepeatAll());
	}

	private static AlertSettings s(Notification n, AlertSound sound, int vol, boolean rep)
	{
		return new AlertSettings(n, sound, vol, rep);
	}

	private static AlertSettings own(CombatVitalsConfig config, ActivityAlerts.Type type)
	{
		switch (type)
		{
			case INVENTORY_FULL:
				return s(config.alertInventoryFull(), config.soundInventoryFull(), config.volumeInventoryFull(), config.repeatInventoryFull());
			case GATHERING_STOPPED:
				return s(config.alertGatheringStopped(), config.soundGatheringStopped(), config.volumeGatheringStopped(), config.repeatGatheringStopped());
			case THIEVING_STOPPED:
				return s(config.alertThievingStopped(), config.soundThievingStopped(), config.volumeThievingStopped(), config.repeatThievingStopped());
			case PRODUCTION_FINISHED:
				return s(config.alertMakeFinished(), config.soundMakeFinished(), config.volumeMakeFinished(), config.repeatMakeFinished());
			case SPOT_MOVED:
				return s(config.alertSpotMoved(), config.soundSpotMoved(), config.volumeSpotMoved(), config.repeatSpotMoved());
			case STUNNED:
				return s(config.alertStunned(), config.soundStunned(), config.volumeStunned(), config.repeatStunned());
			case COIN_POUCH_CAP:
				return s(config.alertCoinPouch(), config.soundCoinPouch(), config.volumeCoinPouch(), config.repeatCoinPouch());
			case NECKLACE_BROKE:
				return s(config.alertNecklaceBroke(), config.soundNecklaceBroke(), config.volumeNecklaceBroke(), config.repeatNecklaceBroke());
			case LOW_RUN_ENERGY:
				return s(config.alertLowRunEnergy(), config.soundLowRunEnergy(), config.volumeLowRunEnergy(), config.repeatLowRunEnergy());
			case RECLICK_SOON:
				return s(config.alertReclickSoon(), config.soundReclickSoon(), config.volumeReclickSoon(), config.repeatReclickSoon());
			case AUTO_STOP_SOON:
				return s(config.alertAutoStopSoon(), config.soundAutoStopSoon(), config.volumeAutoStopSoon(), config.repeatAutoStopSoon());
			case WRONG_WORLD:
				return s(config.alertWrongWorld(), config.soundWrongWorld(), config.volumeWrongWorld(), config.repeatWrongWorld());
			case NO_STOKING:
				return s(config.alertNoStoking(), config.soundNoStoking(), config.volumeNoStoking(), config.repeatNoStoking());
			case COKE_LOW:
				return s(config.alertCokeLow(), config.soundCokeLow(), config.volumeCokeLow(), config.repeatCokeLow());
			case BIRD_NEST:
				return s(config.alertBirdNest(), config.soundBirdNest(), config.volumeBirdNest(), config.repeatBirdNest());
			case CLUE_DROP:
				return s(config.alertClueDrop(), config.soundClueDrop(), config.volumeClueDrop(), config.repeatClueDrop());
			case FORESTRY_EVENT:
				return s(config.alertForestryEvent(), config.soundForestryEvent(), config.volumeForestryEvent(), config.repeatForestryEvent());
			case PET:
				return s(config.alertPet(), config.soundPet(), config.volumePet(), config.repeatPet());
			case LEVEL_UP:
				return s(config.alertLevelUp(), config.soundLevelUp(), config.volumeLevelUp(), config.repeatLevelUp());
			case SKILLING_EVENT:
				return s(config.alertSkillingEvent(), config.soundSkillingEvent(), config.volumeSkillingEvent(), config.repeatSkillingEvent());
			case RANDOM_EVENT:
				return s(config.alertRandomEvent(), config.soundRandomEvent(), config.volumeRandomEvent(), config.repeatRandomEvent());
			case METHOD_STOPPED:
			default:
				return s(config.alertMethodStopped(), config.soundMethodStopped(), config.volumeMethodStopped(), config.repeatMethodStopped());
		}
	}

	/**
	 * The same notification with RuneLite's sound off, for when the plugin
	 * plays its own: tray, flash, focus and the rest stay as the user set
	 * them. A notification that does not override RuneLite's settings gets
	 * them copied in, the way {@code Notifier} would apply them, since
	 * {@code Notifier} ignores the fields of one that is not an override.
	 */
	static Notification quiet(Notification notification, RuneLiteConfig defaults)
	{
		if (notification.isOverride() && notification.isInitialized())
		{
			return notification.withSound(NotificationSound.OFF);
		}
		return notification
			.withOverride(true)
			.withInitialized(true)
			.withTray(defaults.enableTrayNotifications())
			.withRequestFocus(defaults.notificationRequestFocus())
			.withSound(NotificationSound.OFF)
			.withVolume(defaults.notificationVolume())
			.withTimeout(defaults.notificationTimeout())
			.withGameMessage(defaults.enableGameMessageNotification())
			.withFlash(defaults.flashNotification())
			.withFlashColor(defaults.notificationFlashColor())
			.withSendWhenFocused(defaults.sendNotificationsWhenFocused());
	}

	/** The alert is on at all; off, it neither notifies nor sounds nor repeats. */
	boolean enabled()
	{
		return notification != null && notification.isEnabled();
	}
}
