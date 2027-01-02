package com.improvedchat.overlay;

import com.google.gson.Gson;
import com.improvedchat.model.FontSize;
import com.improvedchat.model.TextAlignment;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.Test;
import static org.junit.Assert.*;

public class OverlayFontTest
{
	private final Gson gson = new Gson();

	@Test
	public void oldPresetsRetainTheirFacesAndNewSizesRoundTrip()
	{
		for (String name : new String[] { "SMALL", "REGULAR", "LARGE", "EXTRA_LARGE", "unknown" })
		{
			OverlayConfig config = gson.fromJson("{\"fontSize\":\"" + name + "\"}", OverlayConfig.class);
			FontSize old = config.getFontSize();
			assertEquals(name.equals("SMALL") ? 12 : name.equals("LARGE") ? 20
					: name.equals("EXTRA_LARGE") ? 24 : 16, old.getPixels("Arial"));
			assertEquals(name.equals("SMALL"), old == FontSize.SMALL);
		}
		assertEquals(8, FontSize.pixels(-5).getPixels("Arial"));
		assertEquals(48, FontSize.pixels(Integer.MAX_VALUE).getPixels("Arial"));
		OverlayConfig config = OverlayConfig.defaultAllOverlay();
		config.setFontSize(FontSize.pixels(19));
		OverlayConfig restored = OverlayConfigStore.read(gson, gson.toJson(java.util.List.of(config))).get(0);
		assertSame(config.getFontSize(), restored.getFontSize());
	}

	@Test
	public void sampleAndRendererUseExactSizesAndIconAdvance()
	{
		OverlayConfig config = OverlayConfig.defaultAllOverlay();
		BufferedImage canvas = new BufferedImage(250, 200, BufferedImage.TYPE_INT_ARGB);
		BufferedImage icon = new BufferedImage(13, 14, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = canvas.createGraphics();
		try
		{
			for (String family : new String[] { "RuneScape", "Arial", "Georgia", "Tahoma", "Verdana", "Segoe UI", "Courier New" })
				for (boolean bold : new boolean[] { false, true })
					for (int px : new int[] { 8, 11, 12, 16, 17, 23, 32, 48 })
					{
						config.setFontFamily(family);
						config.setBoldText(bold);
						config.setFontSize(FontSize.pixels(px));
						FontSize size = config.getFontSize();
						java.awt.FontMetrics metrics = FontStyler.setupGraphics(g, size, config);
						assertEquals(px, metrics.getFont().getSize());
						assertEquals(bold, metrics.getFont().isBold());
						assertEquals(metrics.getFont(), FontStyler.setupText(g, size, config).getFont());
						assertEquals(Math.round(13 * px / 16f) + 2, ChatRenderUtils.drawIcon(g, icon, size, metrics, 0, 80));
					}
		}
		finally
		{
			g.dispose();
		}
	}

	@Test
	public void copyingStyleKeepsTheDestinationIndependent()
	{
		OverlayConfig a = OverlayConfig.defaultAllOverlay(), b = OverlayConfig.defaultPrivateOverlay();
		String id = b.getId();
		java.util.Set<?> channels = new java.util.HashSet<>(b.getMessageTypes());
		int width = b.getWidgetWidth();
		a.setFontFamily("Arial");
		a.setFontSize(FontSize.pixels(21));
		a.setLineSpacing(7);
		a.setTextAlignment(TextAlignment.RIGHT);
		a.setBoldText(true);
		a.setShowTimestamp(!b.isShowTimestamp());
		b.copyTextStyleFrom(a);
		assertEquals(id, b.getId());
		assertEquals(width, b.getWidgetWidth());
		assertEquals(channels, b.getMessageTypes());
		assertNotEquals(a.isShowTimestamp(), b.isShowTimestamp());
		assertTrue(b.isBoldText());
		assertEquals("Arial", b.getFontFamily());
		assertEquals(7, b.getLineSpacing());
		assertEquals(TextAlignment.RIGHT, b.getTextAlignment());
		a.setFontSize(FontSize.REGULAR);
		assertEquals(21, b.getFontSize().getPixels(b.getFontFamily()));
	}
}
