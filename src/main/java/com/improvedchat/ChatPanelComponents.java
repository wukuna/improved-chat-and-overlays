package com.improvedchat;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SpinnerNumberModel;
import static com.improvedchat.ChatPanelTooltips.tooltipFor;

final class ChatPanelComponents
{
	static final Color BG = new Color(31, 34, 39);
	static final Color CARD = new Color(41, 45, 52);
	static final Color CARD_ALT = new Color(49, 54, 62);
	static final Color CONTROL = new Color(27, 30, 35);
	static final Color BORDER = new Color(68, 74, 84);
	static final Color TEXT = new Color(232, 235, 240);
	static final Color MUTED = new Color(151, 159, 171);
	static final Color ACCENT = new Color(61, 181, 218);
	static final Color DANGER = new Color(225, 86, 86);
	final Component owner;

	ChatPanelComponents(Component owner)
	{
		this.owner = owner;
	}

	Component help(String text)
	{
		JTextArea area = new JTextArea(text)
		{
			@Override
			public Dimension getPreferredSize()
			{
				int width = getParent() != null && getParent().getWidth() > 0
						? getParent().getWidth() - getParent().getInsets().left - getParent().getInsets().right
						: Math.max(140, owner.getWidth() - 48);
				setSize(Math.max(100, width), Short.MAX_VALUE);
				Dimension preferred = super.getPreferredSize();
				return new Dimension(width, preferred.height);
			}

			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}

			@Override
			public Dimension getMinimumSize()
			{
				return new Dimension(0, getPreferredSize().height);
			}
		};
		area.setEditable(false);
		area.setFocusable(false);
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setOpaque(false);
		area.setForeground(MUTED);
		area.setFont(UIManager.getFont("Label.font"));
		area.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
		area.setAlignmentX(Component.LEFT_ALIGNMENT);
		return area;
	}

	static void onTextChange(javax.swing.text.Document document, Runnable save)
	{
		document.addDocumentListener(new DocumentListener()
		{
			public void insertUpdate(DocumentEvent event)
			{
				save.run();
			}

			public void removeUpdate(DocumentEvent event)
			{
				save.run();
			}

			public void changedUpdate(DocumentEvent event)
			{
				save.run();
			}
		});
	}

	static Component textFieldRow(String name, String value, java.util.function.Consumer<String> setter)
	{
		JTextField field = new JTextField(value);
		styleField(field);
		onTextChange(field.getDocument(), () -> setter.accept(field.getText()));
		field.addFocusListener(new FocusAdapter()
		{
			@Override
			public void focusLost(FocusEvent e)
			{
				setter.accept(field.getText());
			}
		});
		return controlRow(name, field);
	}

	static Component textAreaRow(String name, String value, java.util.function.Consumer<String> setter)
	{
		JTextArea area = new JTextArea(value == null ? "" : value, 3, 12);
		area.setName(name);
		area.setToolTipText(tooltipFor(name));
		area.setLineWrap(false);
		area.setBackground(CONTROL);
		area.setForeground(TEXT);
		area.setCaretColor(TEXT);
		area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
		area.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
		onTextChange(area.getDocument(), () -> setter.accept(area.getText()));
		area.addFocusListener(new FocusAdapter()
		{
			@Override
			public void focusLost(FocusEvent e)
			{
				setter.accept(area.getText());
			}
		});
		JScrollPane scroller = new JScrollPane(area);
		scroller.setPreferredSize(new Dimension(180, 86));
		scroller.setBorder(BorderFactory.createLineBorder(BORDER));
		scroller.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		JPanel row = panel(CARD);
		row.setLayout(new BorderLayout(0, 4));
		row.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118));
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		JLabel title = label(name, TEXT, 12, Font.PLAIN);
		title.setLabelFor(area);
		row.add(title, BorderLayout.NORTH);
		row.add(scroller, BorderLayout.CENTER);
		return row;
	}

	static Component checkRow(String name, boolean selected, java.util.function.Consumer<Boolean> setter)
	{
		JCheckBox box = new JCheckBox(name, selected);
		box.setOpaque(false);
		box.setForeground(TEXT);
		box.setFont(UIManager.getFont("Label.font"));
		box.setFocusPainted(true);
		box.setName(name);
		box.setAlignmentX(Component.LEFT_ALIGNMENT);
		box.addActionListener(e -> setter.accept(box.isSelected()));
		JPanel row = panel(CARD);
		row.setLayout(new BorderLayout());
		row.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		box.setToolTipText(tooltipFor(name));
		row.add(box, BorderLayout.CENTER);
		return row;
	}

	private static void commitNumber(SpinnerNumberModel model, JTextField field, int min, int max)
	{
		int value;
		try
		{
			value = Integer.parseInt(field.getText().trim());
		}
		catch (NumberFormatException invalid)
		{
			value = (int) model.getValue();
		}
		if (value >= min && value <= max)
			model.setValue(value);
		field.setText(model.getValue().toString());
	}

	static Component spinnerRow(String name, int value, int min, int max, int step,
			java.util.function.Consumer<Integer> setter)
	{
		SpinnerNumberModel model = new SpinnerNumberModel(value, min, max, step);
		JSpinner spinner = new JSpinner(model);
		JTextField field = new JTextField(Integer.toString(value));
		field.setHorizontalAlignment(JTextField.RIGHT);
		field.setToolTipText(tooltipFor(name) + " (" + min + " to " + max + ")");
		spinner.setEditor(field);
		field.addActionListener(e -> commitNumber(model, field, min, max));
		field.addFocusListener(new FocusAdapter()
		{
			@Override
			public void focusLost(FocusEvent event)
			{
				if (!event.isTemporary())
					commitNumber(model, field, min, max);
			}
		});
		spinner.setPreferredSize(new Dimension(94, 24));
		spinner.setMaximumSize(new Dimension(94, 24));
		spinner.addChangeListener(e ->
		{
			int current = (int) spinner.getValue();
			field.setText(Integer.toString(current));
			setter.accept(current);
		});
		return controlRow(name, spinner);
	}

	static <T> Component comboRow(String name, T[] values, T selected, java.util.function.Consumer<T> setter)
	{
		JComboBox<T> combo = new JComboBox<>(values);
		combo.setSelectedItem(selected);
		combo.setPreferredSize(new Dimension(112, 24));
		combo.setMaximumSize(new Dimension(112, 24));
		combo.addActionListener(e -> setter.accept((T) combo.getSelectedItem()));
		return controlRow(name, combo);
	}

	static Component colorRow(String name, Color color, java.util.function.Consumer<Color> setter)
	{
		JButton swatch = colorButton(color, "");
		swatch.addActionListener(e ->
		{
			Color chosen = JColorChooser.showDialog(swatch, name, swatch.getBackground());
			if (chosen != null)
			{
				setter.accept(chosen);
				swatch.setBackground(chosen);
			}
		});
		return controlRow(name, swatch);
	}

	static Component controlRow(String name, Component control)
	{
		JPanel row = panel(CARD);
		row.setLayout(new BorderLayout(0, 3));
		row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
		boolean compact = control instanceof JSpinner || control instanceof JButton;
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, compact ? 32 : 51));
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		JLabel title = label(name, TEXT, 12, Font.PLAIN);
		title.setLabelFor(control);
		control.setName(name);
		if (control instanceof javax.swing.JComponent)
		{
			((javax.swing.JComponent) control).getAccessibleContext().setAccessibleName(name);
		}
		if (control instanceof javax.swing.JComponent)
			((javax.swing.JComponent) control).setToolTipText(tooltipFor(name));
		title.setToolTipText(tooltipFor(name));
		row.add(title, compact ? BorderLayout.CENTER : BorderLayout.NORTH);
		row.add(control, compact ? BorderLayout.EAST : BorderLayout.CENTER);
		return row;
	}

	static JButton colorButton(Color color, String text)
	{
		Color c = color == null ? Color.WHITE : color;
		JButton b = new JButton(text);
		b.setBackground(c);
		b.setForeground(contrast(c));
		b.setOpaque(true);
		b.setFocusPainted(true);
		b.setMargin(new Insets(2, 5, 2, 5));
		b.setToolTipText(tooltipFor(text));
		b.setBorder(BorderFactory.createLineBorder(BORDER));
		b.setPreferredSize(new Dimension(54, 23));
		b.setMaximumSize(new Dimension(54, 23));
		return b;
	}

	static JLabel pageTitle(String title)
	{
		JLabel l = label("", TEXT, 11, Font.BOLD);
		PlainText.set(l, title);
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		return l;
	}

	static WidthTrackingPanel verticalPage()
	{
		WidthTrackingPanel p = new WidthTrackingPanel();
		p.setBackground(BG);
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setBorder(BorderFactory.createEmptyBorder(7, 7, 10, 7));
		return p;
	}

	static JScrollPane scroll(Component c)
	{
		JScrollPane sp = new JScrollPane(c);
		sp.setBorder(null);
		sp.setBackground(BG);
		sp.getViewport().setBackground(BG);
		sp.getVerticalScrollBar().setUnitIncrement(16);
		sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		return sp;
	}

	static JPanel panel(Color color)
	{
		JPanel p = new JPanel();
		p.setBackground(color);
		p.setOpaque(true);
		return p;
	}

	static JLabel label(String text, Color color, int size, int style)
	{
		JLabel l = new JLabel(text);
		l.setForeground(color);
		Font base = UIManager.getFont("Label.font");
		l.setFont(base == null ? new Font(Font.SANS_SERIF, style, Math.max(12, size))
				: base.deriveFont(style, Math.max(base.getSize2D(), size)));
		return l;
	}

	static JButton button(String text)
	{
		JButton b = new JButton(text);
		b.setToolTipText(tooltipFor(text));
		b.setFocusPainted(true);
		b.setMargin(new Insets(3, 6, 3, 6));
		b.setBackground(CARD_ALT);
		b.setForeground(TEXT);
		b.setFont(UIManager.getFont("Label.font"));
		return b;
	}

	static void styleField(JTextField field)
	{
		field.setBackground(CONTROL);
		field.setForeground(TEXT);
		field.setCaretColor(TEXT);
		field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
				BorderFactory.createEmptyBorder(2, 4, 2, 4)));
		field.setPreferredSize(new Dimension(102, 24));
		field.setMaximumSize(new Dimension(102, 24));
	}

	static void alignStackChildren(JPanel p)
	{
		for (Component c : p.getComponents())
		{
			if (c instanceof javax.swing.JComponent)
			{
				((javax.swing.JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
			}
		}
	}

	static Color contrast(Color c)
	{
		int lum = c.getRed() * 299 + c.getGreen() * 587 + c.getBlue() * 114;
		return lum > 150000 ? Color.BLACK : Color.WHITE;
	}

	static String pretty(String raw)
	{
		String s = raw.toLowerCase(Locale.ROOT).replace('_', ' ');
		StringBuilder b = new StringBuilder();
		boolean upper = true;
		for (int i = 0; i < s.length(); i++)
		{
			char c = s.charAt(i);
			if (upper && Character.isLetter(c))
			{
				b.append(Character.toUpperCase(c));
				upper = false;
			}
			else
			{
				b.append(c);
			}
			if (c == ' ')
				upper = true;
		}
		return b.toString();
	}

	static void enableTree(Component component, boolean enabled)
	{
		component.setEnabled(enabled);
		if (component instanceof java.awt.Container)
		{
			for (Component child : ((java.awt.Container) component).getComponents())
				enableTree(child, enabled);
		}
	}

	static final class WidthTrackingPanel extends JPanel implements Scrollable
	{
		@Override
		public Component add(Component comp)
		{
			if (comp instanceof javax.swing.JComponent)
			{
				((javax.swing.JComponent) comp).setAlignmentX(Component.LEFT_ALIGNMENT);
			}
			return super.add(comp);
		}

		@Override
		public Dimension getPreferredScrollableViewportSize()
		{
			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction)
		{
			return 16;
		}

		@Override
		public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction)
		{
			return Math.max(32, visibleRect.height - 32);
		}

		@Override
		public boolean getScrollableTracksViewportWidth()
		{
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight()
		{
			return false;
		}
	}
}
