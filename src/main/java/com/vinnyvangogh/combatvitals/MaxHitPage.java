package com.vinnyvangogh.combatvitals;

import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.function.*;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Skill;
import net.runelite.client.util.AsyncBufferedImage;

/**
 * The Max Hit page of the sidebar: max hit, chance to hit and average damage
 * against an NPC, from {@link MaxHit}. Every box can be typed over, so "what
 * if I swap this weapon" is a new strength bonus, and "Use what I wear" fills
 * them from the game. NPC targets only. Swing thread only.
 */
final class MaxHitPage extends VitalsSidePanel.Column
{
	/** What the game says now, read on the client thread; -1 where a value is not known. */
	static final class Snapshot
	{
		int attack = 1;
		int strength = 1;
		int ranged = 1;
		int magic = 1;
		int attackBonus;
		int strengthBonus;
		int rangedAttack;
		int rangedStrength;
		int magicAttack;
		double magicDamagePercent;
		String target = "";
		int targetMagicLevel = -1;
		int targetMagicDefence = -1;
		/** What is worn, by equipment slot index (0 head ... 13 ammo); 0, null and null where the slot is empty. */
		final int[] itemIds = new int[SLOTS];
		final String[] itemNames = new String[SLOTS];
		final BufferedImage[] itemIcons = new BufferedImage[SLOTS];

		/** The worn items and the levels the numbers come from: same key, same setup. */
		String setupKey()
		{
			return Arrays.toString(itemIds) + attack + "/" + strength + "/" + ranged + "/" + magic;
		}
	}

	/** The game's equipment slots (EquipmentInventorySlot), by index. */
	static final int SLOTS = 14;
	/** The paper-doll, a row each: slot indexes, -1 for a gap. Head; cape, amulet, ammo; weapon, body, shield; legs; gloves, boots, ring. */
	private static final int[][] DOLL = {{-1, 0, -1}, {1, 2, 13}, {3, 4, 5}, {-1, 7, -1}, {9, 10, 12}};
	private static final String[] SLOT_NAMES = {"Head", "Cape", "Neck", "Weapon", "Body", "Shield", "", "Legs", "",
		"Hands", "Feet", "", "Ring", "Ammo"};
	/** The setup is read again this often while the page is showing, in milliseconds. */
	private static final int POLL_MILLIS = 2000;

	/** Reads the snapshot off the Swing thread and hands it back on it. */
	interface Source
	{
		void request(Consumer<Snapshot> done);
	}

	private static final class Option
	{
		final String name;
		final double a;
		final double b;
		final double c;

		Option(String[] r)
		{
			name = r[2];
			a = Double.parseDouble(r[3]);
			b = Double.parseDouble(r[4]);
			c = r.length > 5 ? Double.parseDouble(r[5]) : 0.0;
		}
	}

	private static final String[] STYLES = {"Melee", "Ranged", "Magic"};
	@SuppressWarnings("unchecked")
	private static final List<Option>[][] TABLES = new List[3][3];

	static
	{
		for (int k = 0; k < 3; k++)
		{
			for (int s = 0; s < 3; s++)
			{
				TABLES[k][s] = new ArrayList<>();
			}
		}
		for (String[] r : Tsv.rows("max_hit.tsv"))
		{
			int k = "P".equals(r[0]) ? 0 : "S".equals(r[0]) ? 1 : 2;
			TABLES[k][Integer.parseInt(r[1])].add(new Option(r));
		}
	}

	private final Source source;
	private final JComboBox<String> style = new JComboBox<>(STYLES);
	private final JComboBox<String> prayer = new JComboBox<>();
	private final JComboBox<String> stance = new JComboBox<>();
	private final JComboBox<String> voidSet = new JComboBox<>();
	private final JSpinner attackLevel = spinner(99, 1, 126);
	private final JSpinner strengthLevel = spinner(99, 1, 126);
	private final JSpinner attackBonus = spinner(0, -200, 400);
	private final JSpinner strengthBonus = spinner(0, -200, 400);
	private final JSpinner spellBase = spinner(30, 0, 100);
	private final JSpinner damagePercent = spinner(0, 0, 200);
	private final JSpinner otherPercent = spinner(100, 0, 500);
	private final JSpinner targetLevel = spinner(100, 1, 1500);
	private final JSpinner targetDefence = spinner(0, -200, 600);
	private final JSpinner speed = spinner(4, 1, 10);
	private final JLabel target = new JLabel(" ");
	private final JLabel result = new JLabel();
	private boolean loading;

	private final Function<Skill, BufferedImage> icons;
	private final VitalsSidePanel.Column worn = new VitalsSidePanel.Column();
	private final Timer poll;
	private String lastSetup = "";

	MaxHitPage(Source source)
	{
		this(source, null);
	}

	/** {@code icons} gives a skill's small icon for the levels row; null shows names alone. */
	MaxHitPage(Source source, Function<Skill, BufferedImage> icons)
	{
		this.source = source;
		this.icons = icons;
		this.poll = new Timer(POLL_MILLIS, e -> source.request(this::auto));
		add(VitalsSidePanel.text("Max hit and chance to hit against an NPC, from what you are wearing and your "
			+ "current levels (boosts included), read from the game while this page is open. Type over any box "
			+ "for a what-if. Special attacks and set effects are not modelled; use Other % for Slayer helm, "
			+ "Salve or similar.", PanelStyle.MUTED));

		Card gear = Card.of(PanelStyle.ACCENT);
		gear.add(VitalsSidePanel.heading("Worn and levels used"));
		gear.add(worn);
		add(gear);

		Card inputs = Card.of(PanelStyle.ACCENT);
		inputs.add(VitalsSidePanel.heading("Your setup"));
		JButton use = new JButton("Read from the game now");
		use.setFont(PanelStyle.body());
		use.setFocusable(false);
		use.addActionListener(e -> source.request(this::fill));
		inputs.add(use);
		String[] labels = {"Style", "Attack level", "Strength / damage level", "Prayer", "Stance", "Void",
			"Attack bonus", "Strength bonus", "Spell max hit", "Magic damage %", "Other multiplier %",
			"Attack speed (ticks)"};
		JComponent[] controls = {style, attackLevel, strengthLevel, prayer, stance, voidSet,
			attackBonus, strengthBonus, spellBase, damagePercent, otherPercent, speed};
		for (int i = 0; i < labels.length; i++)
		{
			inputs.add(labelled(labels[i], controls[i]));
		}
		add(inputs);

		Card targetCard = Card.of(null);
		targetCard.add(VitalsSidePanel.heading("Target NPC"));
		target.setFont(PanelStyle.body());
		target.setForeground(PanelStyle.SOFT);
		targetCard.add(target);
		targetCard.add(labelled("Defence level", targetLevel));
		targetCard.add(labelled("Defence bonus", targetDefence));
		add(targetCard);

		Card out = Card.of(PanelStyle.ACCENT);
		out.add(VitalsSidePanel.heading("Result"));
		result.setFont(PanelStyle.body());
		result.setForeground(PanelStyle.TEXT);
		out.add(result);
		add(out);

		style.addActionListener(e -> styleChanged());
		for (JComboBox<String> c : Arrays.asList(prayer, stance, voidSet))
		{
			c.addActionListener(e -> recompute());
		}
		for (JSpinner s : Arrays.asList(attackLevel, strengthLevel, attackBonus, strengthBonus,
			spellBase, damagePercent, otherPercent, targetLevel, targetDefence, speed))
		{
			s.addChangeListener(e -> recompute());
		}
		styleChanged();
		showWorn(new Snapshot());
		// Read the game whenever the page comes into view, and keep reading while it is: a swap or a boost
		// changes the numbers without a click.
		addHierarchyListener(e ->
		{
			if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0)
			{
				return;
			}
			if (isShowing())
			{
				source.request(this::auto);
				poll.start();
			}
			else
			{
				poll.stop();
			}
		});
	}

	/** Refills the boxes only when the worn items or levels are not the ones already shown, so a what-if survives. */
	void auto(Snapshot s)
	{
		if (!s.setupKey().equals(lastSetup))
		{
			fill(s);
		}
	}

	/** The worn items as a paper-doll of icons, then the four levels the numbers use. */
	private void showWorn(Snapshot s)
	{
		worn.removeAll();
		for (int[] row : DOLL)
		{
			JPanel line = new JPanel(new GridLayout(1, 3, 2, 2));
			line.setOpaque(false);
			for (int slot : row)
			{
				line.add(slot < 0 ? new JLabel() : slotCell(s, slot));
			}
			line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
			worn.add(line);
		}
		JPanel levels = new JPanel(new GridLayout(1, 4, 2, 2));
		levels.setOpaque(false);
		levels.setBorder(new EmptyBorder(PanelStyle.S, 0, 0, 0));
		levels.add(level(Skill.ATTACK, s.attack));
		levels.add(level(Skill.STRENGTH, s.strength));
		levels.add(level(Skill.RANGED, s.ranged));
		levels.add(level(Skill.MAGIC, s.magic));
		worn.add(levels);
		worn.revalidate();
		worn.repaint();
	}

	private JComponent slotCell(Snapshot s, int slot)
	{
		JLabel cell = new JLabel("", SwingConstants.CENTER);
		cell.setOpaque(true);
		cell.setBackground(PanelStyle.TRACK);
		cell.setPreferredSize(new Dimension(36, 34));
		if (s.itemIcons[slot] == null)
		{
			cell.setToolTipText(SLOT_NAMES[slot] + ": empty");
			return cell;
		}
		cell.setToolTipText(SLOT_NAMES[slot] + ": " + s.itemNames[slot]);
		if (s.itemIcons[slot] instanceof AsyncBufferedImage)
		{
			((AsyncBufferedImage) s.itemIcons[slot]).addTo(cell);
		}
		else
		{
			cell.setIcon(new ImageIcon(s.itemIcons[slot]));
		}
		return cell;
	}

	private JComponent level(Skill skill, int level)
	{
		JLabel l = new JLabel(String.valueOf(level), SwingConstants.CENTER);
		l.setFont(PanelStyle.body());
		l.setForeground(PanelStyle.TEXT);
		l.setToolTipText(skill.getName() + " level used: " + level);
		BufferedImage image = icons == null ? null : icons.apply(skill);
		if (image != null)
		{
			l.setIcon(new ImageIcon(image));
		}
		else
		{
			l.setText(skill.getName().substring(0, 3) + " " + level);
		}
		return l;
	}

	/** Test hook: the setup last shown. */
	String lastSetup()
	{
		return lastSetup;
	}

	private static JSpinner spinner(int value, int min, int max)
	{
		JSpinner s = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
		s.setFont(PanelStyle.body());
		return s;
	}

	private static JComponent labelled(String text, JComponent control)
	{
		JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		JLabel label = new JLabel(text);
		label.setFont(PanelStyle.body());
		label.setForeground(PanelStyle.SOFT);
		label.setPreferredSize(new Dimension(110, 22));
		control.setFont(PanelStyle.body());
		row.add(label, BorderLayout.WEST);
		row.add(control, BorderLayout.CENTER);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		return row;
	}

	private int styleIndex()
	{
		return Math.max(0, style.getSelectedIndex());
	}

	private void styleChanged()
	{
		int s = styleIndex();
		loading = true;
		fillCombo(prayer, TABLES[0][s]);
		fillCombo(stance, TABLES[1][s]);
		fillCombo(voidSet, TABLES[2][s]);
		loading = false;
		recompute();
	}

	private static void fillCombo(JComboBox<String> box, List<Option> rows)
	{
		box.removeAllItems();
		for (Option r : rows)
		{
			box.addItem(r.name);
		}
	}

	/** Fills the boxes from what the game reports. */
	void fill(Snapshot s)
	{
		lastSetup = s.setupKey();
		showWorn(s);
		loading = true;
		int st = styleIndex();
		attackLevel.setValue(st == 0 ? s.attack : st == 1 ? s.ranged : s.magic);
		strengthLevel.setValue(st == 0 ? s.strength : st == 1 ? s.ranged : s.magic);
		attackBonus.setValue(st == 0 ? s.attackBonus : st == 1 ? s.rangedAttack : s.magicAttack);
		if (st == 2)
		{
			damagePercent.setValue((int) Math.round(s.magicDamagePercent));
		}
		else
		{
			strengthBonus.setValue(st == 0 ? s.strengthBonus : s.rangedStrength);
		}
		if (s.targetMagicLevel >= 0 && st == 2)
		{
			targetLevel.setValue(s.targetMagicLevel);
			targetDefence.setValue(s.targetMagicDefence);
		}
		target.setText(s.target.isEmpty() ? "No NPC targeted. Type its defence below."
			: s.target + (st == 2 && s.targetMagicLevel < 0 ? " (not in the table: type its Magic defence)" : ""));
		loading = false;
		recompute();
	}

	private void recompute()
	{
		if (loading)
		{
			return;
		}
		int st = styleIndex();
		Option p = TABLES[0][st].get(Math.max(0, prayer.getSelectedIndex()));
		Option stn = TABLES[1][st].get(Math.max(0, stance.getSelectedIndex()));
		Option v = TABLES[2][st].get(Math.max(0, voidSet.getSelectedIndex()));
		double other = value(otherPercent) / 100.0;
		int max = st == 2
			? MaxHit.magic(value(spellBase), value(damagePercent) + v.c, other)
			: MaxHit.physical(value(strengthLevel), p.b, (int) stn.b, v.b, value(strengthBonus), other);
		long attack = MaxHit.attackRoll(value(attackLevel), p.a, (int) stn.a, v.a, value(attackBonus));
		double chance = MaxHit.hitChance(attack, MaxHit.defenceRoll(value(targetLevel), value(targetDefence)));
		double avg = MaxHit.expectedHit(max, chance);
		result.setText(String.format(Locale.ROOT,
			"<html>Max hit: <b>%d</b><br>Chance to hit: <b>%.1f%%</b><br>Average per attack: <b>%.2f</b>"
				+ "<br>Damage per second: <b>%.2f</b></html>",
			max, chance * 100, avg, MaxHit.dps(avg, value(speed))));
	}

	private static int value(JSpinner s)
	{
		return ((Number) s.getValue()).intValue();
	}
}
