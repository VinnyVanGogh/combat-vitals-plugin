package com.vinnyvangogh.combatvitals;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import lombok.RequiredArgsConstructor;
import net.runelite.client.config.*;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.components.colorpicker.*;
import net.runelite.client.util.ColorUtil;

/**
 * The sidebar panel's inputs, one per setting, built from RuneLite's own
 * description of it ({@link ConfigItemDescriptor}: name, tooltip, type,
 * range), so a setting reads the same here as in RuneLite's list. Each input
 * writes its key through the {@link ConfigStore} and redraws from it in
 * {@link #loadAll}; a redraw never writes back.
 *
 * <p>Swing thread only.
 */
@RequiredArgsConstructor
final class SettingControls
{
	/** An input bound to one key. */
	interface Bound
	{
		JComponent view();

		/** Shows the stored value. */
		void load();
	}

	private static final Color TEXT = Color.WHITE;

	private final ConfigStore store;
	private final Map<String, ConfigItemDescriptor> items;
	/** Null in tests: the colour button then does nothing. */
	private final ColorPickerManager pickers;
	private final List<Bound> bound = new ArrayList<>();
	private boolean loading;

	/** The setting's name in RuneLite's list, or the key when there is none. */
	String name(String key)
	{
		ConfigItemDescriptor d = items.get(key);
		return d == null ? key : d.name();
	}

	/** The setting's enum type, or null when it is not an enum or the config has no such key. */
	Class<?> enumType(String key)
	{
		ConfigItemDescriptor d = items.get(key);
		return d == null ? null : asEnum(d.getType());
	}

	/** The type as an enum class, or null when it is not one. */
	private static Class<?> asEnum(Object type)
	{
		return type instanceof Class && ((Class<?>) type).isEnum() ? (Class<?>) type : null;
	}

	/** Every bound input shows its stored value; no listener writes meanwhile. */
	void loadAll()
	{
		load(bound);
	}

	private void load(List<Bound> which)
	{
		loading = true;
		try
		{
			for (Bound b : which)
			{
				b.load();
			}
		}
		finally
		{
			loading = false;
		}
	}

	/** Adds something that redraws with the inputs, like a preview. */
	void track(Bound b)
	{
		bound.add(b);
		load(Collections.singletonList(b));
	}

	/** The input for {@code key}, or null when the config has no such key. */
	JComponent control(String key)
	{
		ConfigItemDescriptor d = items.get(key);
		if (d == null)
		{
			return null;
		}
		Bound b = bind(d);
		track(b);
		return b.view();
	}

	private Bound bind(ConfigItemDescriptor d)
	{
		Object type = d.getType();
		if (type == boolean.class || type == Boolean.class)
		{
			return checkbox(d);
		}
		if (type == Notification.class)
		{
			return notificationBox(d);
		}
		if (type == int.class || type == Integer.class)
		{
			return spinner(d);
		}
		if (type == Color.class)
		{
			return colour(d);
		}
		Class<?> enumType = asEnum(type);
		if (enumType != null)
		{
			return choice(d, enumType);
		}
		if (type == String.class)
		{
			return text(d);
		}
		JLabel unsupported = label(d.name());
		return bound(unsupported, () ->
		{
		});
	}

	private Bound checkbox(ConfigItemDescriptor d)
	{
		String key = d.key();
		JCheckBox box = new JCheckBox(d.name());
		small(box, d);
		box.addActionListener(e -> write(key, box.isSelected()));
		return bound(box, () -> box.setSelected(Boolean.TRUE.equals(store.get(key, boolean.class))));
	}

	/** An alert's RuneLite notification: ticking it on or off keeps the rest of the notification as it was. */
	private Bound notificationBox(ConfigItemDescriptor d)
	{
		String key = d.key();
		JCheckBox box = new JCheckBox(d.name());
		small(box, d);
		box.addActionListener(e ->
		{
			Notification now = store.get(key, Notification.class);
			write(key, (now == null ? Notification.ON : now).withEnabled(box.isSelected()));
		});
		return bound(box, () ->
		{
			Notification n = store.get(key, Notification.class);
			box.setSelected(n != null && n.isEnabled());
		});
	}

	private Bound spinner(ConfigItemDescriptor d)
	{
		String key = d.key();
		Range range = d.getRange();
		int min = range == null ? 0 : range.min();
		int max = range == null ? Integer.MAX_VALUE : range.max();
		JSpinner spinner = new JSpinner(new SpinnerNumberModel(min, min, max, 1));
		spinner.setPreferredSize(new Dimension(64, spinner.getPreferredSize().height));
		spinner.setToolTipText(d.getItem().description());
		spinner.addChangeListener(e -> write(key, ((Number) spinner.getValue()).intValue()));
		return bound(row(d, spinner), () ->
		{
			Integer v = store.get(key, int.class);
			spinner.setValue(v == null ? min : Math.max(min, Math.min(max, v)));
		});
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private Bound choice(ConfigItemDescriptor d, Class<?> type)
	{
		String key = d.key();
		JComboBox box = new JComboBox(type.getEnumConstants());
		box.setFont(FontManager.getRunescapeSmallFont());
		box.setToolTipText(d.getItem().description());
		box.addActionListener(e -> write(key, box.getSelectedItem()));
		return bound(row(d, box), () ->
		{
			Object v = store.get(key, type);
			if (v != null)
			{
				box.setSelectedItem(v);
			}
		});
	}

	/** A line of text, written on Enter and when the field loses focus. */
	private Bound text(ConfigItemDescriptor d)
	{
		String key = d.key();
		JTextField field = new JTextField(8);
		field.setToolTipText(d.getItem().description());
		field.addActionListener(e -> write(key, field.getText()));
		field.addFocusListener(new FocusAdapter()
		{
			@Override
			public void focusLost(FocusEvent e)
			{
				write(key, field.getText());
			}
		});
		return bound(row(d, field), () ->
		{
			String v = store.get(key, String.class);
			field.setText(v == null ? "" : v);
		});
	}

	private Bound colour(ConfigItemDescriptor d)
	{
		String key = d.key();
		JButton swatch = new JButton();
		swatch.setFont(FontManager.getRunescapeSmallFont());
		swatch.setFocusable(false);
		swatch.setToolTipText(d.getItem().description());
		swatch.addActionListener(e -> pick(d, swatch));
		return bound(row(d, swatch), () -> paintSwatch(swatch, store.get(key, Color.class)));
	}

	/** RuneLite's own colour picker, as its settings list opens it. */
	private void pick(ConfigItemDescriptor d, JButton swatch)
	{
		if (pickers == null)
		{
			return;
		}
		Color now = store.get(d.key(), Color.class);
		RuneliteColorPicker picker = pickers.create(SwingUtilities.windowForComponent(swatch),
			now == null ? Color.WHITE : now, d.name(), d.getAlpha() == null);
		picker.setLocationRelativeTo(swatch);
		picker.setOnColorChange(c -> paintSwatch(swatch, c));
		picker.setOnClose(c -> write(d.key(), c));
		picker.setVisible(true);
	}

	private static void paintSwatch(JButton swatch, Color c)
	{
		Color shown = c == null ? Color.GRAY : c;
		swatch.setBackground(shown);
		swatch.setForeground(luminance(shown) > 140 ? Color.BLACK : Color.WHITE);
		swatch.setText(ColorUtil.toHexColor(shown).toUpperCase());
	}

	private static int luminance(Color c)
	{
		return (c.getRed() * 299 + c.getGreen() * 587 + c.getBlue() * 114) / 1000;
	}

	private void write(String key, Object value)
	{
		if (!loading && value != null)
		{
			store.set(key, value);
		}
	}

	private static Bound bound(JComponent view, Runnable load)
	{
		return new Bound()
		{
			@Override
			public JComponent view()
			{
				return view;
			}

			@Override
			public void load()
			{
				load.run();
			}
		};
	}

	/** The name on the left, the input on the right, as RuneLite's list lays a setting out. */
	private static JPanel row(ConfigItemDescriptor d, JComponent input)
	{
		JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		JLabel name = label(d.name());
		name.setToolTipText(d.getItem().description());
		row.add(name, BorderLayout.CENTER);
		row.add(input, BorderLayout.EAST);
		return row;
	}

	private static JLabel label(String text)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(TEXT);
		return l;
	}

	private static void small(JCheckBox box, ConfigItemDescriptor d)
	{
		box.setFont(FontManager.getRunescapeSmallFont());
		box.setForeground(TEXT);
		box.setOpaque(false);
		box.setToolTipText(d.getItem().description());
	}
}
