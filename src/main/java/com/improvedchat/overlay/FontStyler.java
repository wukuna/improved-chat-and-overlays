package com.improvedchat.overlay;

import com.improvedchat.model.FontSize;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public final class FontStyler
{
	private FontStyler()
	{
	}

	public static FontMetrics setupGraphics(Graphics2D graphics, FontSize fontSize, OverlayConfig config)
	{
		AttentionEngine.beginOverlay(config);
		return setupText(graphics, fontSize, config);
	}

	static FontMetrics setupText(Graphics2D graphics, FontSize fontSize, OverlayConfig config)
	{
		ChatRenderUtils.setupGraphics(graphics, fontSize);
		Font base = graphics.getFont();
		String family = config == null ? "RuneScape" : config.getFontFamily();
		boolean bold = config != null && config.isBoldText();

		if (family != null && !"RuneScape".equalsIgnoreCase(family))
		{
			int style = bold ? Font.BOLD : Font.PLAIN;
			int size = fontSize == null ? FontSize.DEFAULT : fontSize.getPixels(family);
			graphics.setFont(new Font(family, style, size));
			graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		}
		else if (bold && base != null)
		{
			graphics.setFont(base.deriveFont(Font.BOLD, base.getSize2D()));
		}

		return graphics.getFontMetrics();
	}
}
