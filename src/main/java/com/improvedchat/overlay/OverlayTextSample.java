package com.improvedchat.overlay;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JPanel;

public final class OverlayTextSample extends JPanel
{
	private final OverlayConfig config;

	public OverlayTextSample(OverlayConfig config)
	{
		this.config = config;
		setName("Text sample");
		setToolTipText("Sample text only. Use Preview to see the full overlay in game.");
		setBackground(new Color(27, 30, 35));
		setForeground(new Color(232, 235, 240));
		setAlignmentX(LEFT_ALIGNMENT);
	}

	@Override
	public Dimension getPreferredSize()
	{
		int size = config.getFontSize().getPixels(config.getFontFamily());
		return new Dimension(120, 12 + 3 * size + config.getLineSpacing());
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		super.paintComponent(graphics);
		Graphics2D g = (Graphics2D) graphics.create();
		try
		{
			FontMetrics metrics = FontStyler.setupText(g, config.getFontSize(), config);
			int step = metrics.getHeight() + config.getLineSpacing();
			int baseline = (getHeight() - step - metrics.getHeight()) / 2 + metrics.getAscent();
			g.setColor(getForeground());
			line(g, metrics, "Clan chat", "Clan", baseline);
			g.setColor(new Color(255, 213, 106));
			line(g, metrics, "Loot 1,250 gp", "12 gp", baseline + step);
		}
		finally
		{
			g.dispose();
		}
	}

	private void line(Graphics2D g, FontMetrics metrics, String text, String compact, int y)
	{
		int width = getWidth() - 12;
		if (metrics.stringWidth(text) > width)
			text = compact;
		if (metrics.stringWidth(text) > width)
			text = text.substring(0, 2);
		int x = DynamicChatOverlay.calculateAlignedX(config.getTextAlignment(), 6, width, metrics.stringWidth(text));
		g.drawString(text, x, y);
	}
}
