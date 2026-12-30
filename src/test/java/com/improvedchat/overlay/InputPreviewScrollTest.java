package com.improvedchat.overlay;

import com.improvedchat.ImprovedChatConfig;
import com.improvedchat.ImprovedChatPlugin;
import com.improvedchat.chatbox.offline.ClanChatPresentationService;
import com.improvedchat.model.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Collections;
import javax.imageio.ImageIO;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.widgets.Widget;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class InputPreviewScrollTest
{
	@Test
	public void typedChannelFollowsTheOverlaySourceAndFallsBackToItsPalette()
	{
		Fixture f = new Fixture();
		f.config.setCustomInputColors(true);
		f.config.setInputChannelColor(true);
		f.config.getTextSettings().setChannelColor(4, Color.MAGENTA);
		when(f.colors.opaqueClanChatMessage()).thenReturn(Color.ORANGE);
		when(f.colors.transparentClanChatMessage()).thenReturn(Color.GREEN);
		assertTrue(contains(f.render("//hi"), Color.ORANGE));
		when(f.client.isResized()).thenReturn(true);
		when(f.client.getVarbitValue(net.runelite.api.gameval.VarbitID.CHATBOX_TRANSPARENCY)).thenReturn(1);
		assertTrue(contains(f.render("//hi"), Color.GREEN));
		f.config.getTextSettings().setSource(com.improvedchat.ChatColorSource.OPAQUE);
		assertTrue(contains(f.render("/c hi"), Color.ORANGE));
		f.config.getTextSettings().setSource(com.improvedchat.ChatColorSource.WIDGET);
		assertTrue(contains(f.render("//hi"), Color.MAGENTA));
		f.config.getTextSettings().setSource(com.improvedchat.ChatColorSource.TRANSPARENT);
		assertTrue(contains(f.render("hello"), Color.CYAN));
	}

	@Test
	public void longInputShowsTheSameTailAndKeepsTheNameAcrossFontsAndAlignments()
	{
		Fixture f = new Fixture();
		String tail = " trailing words".repeat(16) + " LATEST END";
		for (String font : new String[] { "RuneScape", "Arial", "Courier New" })
		{
			f.config.setFontFamily(font);
			for (FontSize size : FontSize.values())
				for (TextAlignment alignment : TextAlignment.values())
				{
					f.config.setFontSize(size);
					f.config.setTextAlignment(alignment);
					BufferedImage first = f.render("z".repeat(40) + tail);
					BufferedImage second = f.render("q".repeat(60) + tail);
					samePixels(first, second, 0, 320);
					assertTrue("Typing marker must be visible near the right edge", painted(first, 260, 276));
					assertFalse("Input must stay inside right padding", painted(first, 276, 320));
				}
		}
		f.config.setFontFamily("RuneScape");
		f.config.setFontSize(FontSize.REGULAR);
		f.config.setTextAlignment(TextAlignment.LEFT);
		samePixels(f.render("Hello"), f.render(tail), 4, 34);
	}

	@Test
	public void deletingClearingAndResizingRecomputeTheVisibleInputWithoutRetainedScroll()
	{
		Fixture f = new Fixture();
		f.render("Long sentence ".repeat(20));
		samePixels(new Fixture().render("Hi"), f.render("Hi"), 0, 320);
		f.config.setPreviewOnlyWhenTyping(true);
		assertFalse(painted(f.render(""), 0, 320));
		f.config.setPreviewOnlyWhenTyping(false);
		assertTrue(painted(f.render(""), 0, 320));
		f.overlay.setWidth(150);
		BufferedImage narrow = f.render("Long sentence ".repeat(20));
		assertTrue(painted(narrow, 130, 146));
		assertFalse(painted(narrow, 146, 320));
		f.overlay.setWidth(280);
		samePixels(new Fixture().render("Hi"), f.render("Hi"), 0, 320);
		f.config.setShowInputPreview(false);
		assertFalse(painted(f.render("Hi"), 0, 320));
		f.config.setShowInputPreview(true);
		when(f.client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
		assertFalse(painted(f.render("Hi"), 0, 320));
	}

	@Test
	public void nativeWidgetMarkupAndFallbackRenderTheSameInputAndLeaveItUntouched()
	{
		Fixture f = new Fixture();
		String input = "Some typed text ".repeat(15);
		BufferedImage fallback = f.render(input);
		Widget widget = mock(Widget.class);
		when(f.client.getWidget(InterfaceID.Chatbox.INPUT)).thenReturn(widget);
		when(widget.getText()).thenReturn("<col=ffffff>Alice:</col> " + input + "*");
		samePixels(fallback, f.render(input), 0, 320);
		verify(widget, never()).setText(anyString());
		verify(f.client, never()).setVarcStrValue(anyInt(), anyString());
	}

	@Test
	public void animatedStylesStayClippedAndPreviewIllustratesShortAndLongInput() throws Exception
	{
		Fixture f = new Fixture();
		for (AnimatedTextStyle style : AnimatedTextStyle.values())
		{
			f.config.setAnimatedTextStyle(style);
			BufferedImage image = f.render("Long sentence ".repeat(20));
			assertTrue(style.toString(), painted(image, 260, 276));
			assertFalse(painted(image, 276, 320));
		}
		f.config.setAnimatedTextStyle(AnimatedTextStyle.NORMAL);
		BufferedImage preview = new BufferedImage(380, 160, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = preview.createGraphics();
		g.setColor(new Color(35, 35, 35));
		g.fillRect(0, 0, 380, 160);
		g.setColor(Color.WHITE);
		g.drawString("Short input", 12, 20);
		g.drawImage(f.render("Hello there"), 12, 25, null);
		g.setColor(Color.WHITE);
		g.drawString("Long input: username stays, newest text remains visible", 12, 85);
		g.drawImage(f.render("The beginning of this sentence scrolls away while I keep typing the latest words"), 12,
				90, null);
		g.dispose();
		ImageIO.write(preview, "png", new java.io.File("build/input-preview-scroll.png"));
	}

	private static boolean painted(BufferedImage image, int left, int right)
	{
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = left; x < right; x++)
				if ((image.getRGB(x, y) >>> 24) != 0)
					return true;
		return false;
	}

	private static void samePixels(BufferedImage a, BufferedImage b, int left, int right)
	{
		for (int y = 0; y < a.getHeight(); y++)
			for (int x = left; x < right; x++)
				assertEquals("Pixel " + x + "," + y, a.getRGB(x, y), b.getRGB(x, y));
	}

	@Test
	public void previewColorsOverrideMarkupAndTrackTheSelectedInputWithoutChangingThePalette()
	{
		Fixture f = new Fixture();
		Widget widget = mock(Widget.class);
		when(f.client.getWidget(InterfaceID.Chatbox.INPUT)).thenReturn(widget);
		when(widget.getText()).thenReturn("Alice: <col=0000ff>Press Enter to Chat</col>");
		BufferedImage original = f.render("");
		f.config.setCustomInputColors(true);
		f.config.setInputNameColor(Color.GREEN);
		f.config.setInputPromptColor(Color.RED);
		f.config.setInputTextColor(Color.YELLOW);
		BufferedImage idle = f.render("");
		assertTrue(contains(idle, Color.GREEN));
		assertTrue(contains(idle, Color.RED));
		when(widget.getText()).thenReturn("Alice: <col=0000ff>Hello</col>*");
		assertTrue(contains(f.render("Hello"), Color.YELLOW));
		f.config.setInputChannelColor(true);
		f.config.getTextSettings().setChannelColor(4, Color.MAGENTA);
		when(f.client.getVarcIntValue(VarClientID.CHATBOX_MODE)).thenReturn(2);
		assertTrue(contains(f.render("Hello"), Color.MAGENTA));
		when(f.client.getVarcIntValue(VarClientID.CHATBOX_MODE)).thenReturn(0);
		assertTrue(contains(f.render("Hello"), Color.CYAN));
		f.config.setCustomInputColors(false);
		when(widget.getText()).thenReturn("Alice: <col=0000ff>Press Enter to Chat</col>");
		samePixels(original, f.render(""), 0, 320);
		verify(widget, never()).setText(anyString());
	}

	@Test
	public void channelPreviewTracksDockModesAndLeavesAnimatedMessagesAlone()
	{
		Fixture f = new Fixture();
		f.config.setCustomInputColors(true);
		f.config.setInputChannelColor(true);
		f.config.setInputNameColor(Color.WHITE);
		f.config.setAnimatedTextStyle(AnimatedTextStyle.RGB_STATIC);
		int[] paletteIndexes = { 1, 3, 4, 5, 6 };
		for (int mode = 0; mode < paletteIndexes.length; mode++)
		{
			Color color = new Color(40 + mode * 30, 215, 80);
			f.config.getTextSettings().setChannelColor(paletteIndexes[mode], color);
			when(f.client.getVarcIntValue(VarClientID.CHATBOX_MODE)).thenReturn(mode);
			assertTrue("Input mode " + mode, contains(f.render("Test message"), color));
		}
		assertEquals(AnimatedTextStyle.RGB_STATIC, f.config.getAnimatedTextStyle());
		verify(f.client, never()).setVarcIntValue(anyInt(), anyInt());
	}

	@Test
	public void typedPrefixColorsOnlyTheDraftAndClearingItRestoresTheSelectedMode()
	{
		Fixture f = new Fixture();
		f.config.setCustomInputColors(true);
		f.config.setInputChannelColor(true);
		f.config.setInputNameColor(Color.WHITE);
		f.config.getTextSettings().setChannelColor(3, Color.ORANGE);
		f.config.getTextSettings().setChannelColor(4, Color.MAGENTA);
		f.config.getTextSettings().setChannelColor(5, Color.GREEN);
		f.config.getTextSettings().setChannelColor(6, Color.PINK);
		when(f.client.getVarcIntValue(VarClientID.CHATBOX_MODE)).thenReturn(0);
		assertTrue(contains(f.render("//helloworld"), Color.MAGENTA));
		assertTrue(contains(f.render("///hello"), Color.GREEN));
		assertTrue(contains(f.render("//"), Color.MAGENTA));
		assertTrue(contains(f.render("/"), Color.ORANGE));
		assertTrue(contains(f.render("hello //world"), Color.CYAN));
		assertTrue(contains(f.render("hello"), Color.CYAN));
		assertTrue(contains(f.render("////hello"), Color.GREEN));
		assertTrue(contains(f.render("/@g hello"), Color.MAGENTA));
		assertTrue(contains(f.render("/@P hello"), Color.ORANGE));
		for (int account : new int[] { 4, 5, 6 })
		{
			when(f.client.getVarbitValue(net.runelite.api.gameval.VarbitID.IRONMAN)).thenReturn(account);
			assertTrue(contains(f.render("////hello"), Color.PINK));
			assertTrue(contains(f.render("/g hello"), Color.PINK));
			assertTrue(contains(f.render("/@g hello"), Color.PINK));
		}
		when(f.client.getVarcIntValue(VarClientID.CHATBOX_MODE)).thenReturn(2);
		assertTrue(contains(f.render("/P hello"), Color.CYAN));
		assertTrue(contains(f.render("/@p hello"), Color.CYAN));
		assertTrue(contains(f.render("/GC hello"), Color.GREEN));
		assertTrue(contains(f.render("/@gc hello"), Color.GREEN));
		assertTrue(contains(f.render("/f hello"), Color.ORANGE));
		assertTrue(contains(f.render("/@f hello"), Color.ORANGE));
		assertTrue(contains(f.render("/cat"), Color.ORANGE));
		assertTrue(contains(f.render("regular message"), Color.MAGENTA));
		when(f.client.getVarcIntValue(VarClientID.CHATBOX_MODE)).thenReturn(0);
		assertTrue(contains(f.render("/C hello"), Color.MAGENTA));
		assertTrue(contains(f.render("/@c hello"), Color.MAGENTA));
		verify(f.client, never()).setVarcIntValue(anyInt(), anyInt());
		verify(f.client, never()).setVarcStrValue(anyInt(), anyString());
	}

	@Test
	public void slashPreviewRespectsMarkupAndDisabledChannelColors()
	{
		Fixture f = new Fixture();
		Widget input = mock(Widget.class);
		when(f.client.getWidget(InterfaceID.Chatbox.INPUT)).thenReturn(input);
		when(input.getText()).thenReturn("Alice: <col=0000ff>//hello</col>*");
		f.config.setCustomInputColors(true);
		f.config.setInputTextColor(Color.YELLOW);
		f.config.setInputNameColor(Color.GREEN);
		f.config.getTextSettings().setChannelColor(4, Color.MAGENTA);
		assertTrue(contains(f.render("//hello"), Color.YELLOW));
		f.config.setInputChannelColor(true);
		BufferedImage image = f.render("//hello");
		assertTrue(contains(image, Color.MAGENTA));
		assertTrue(contains(image, Color.GREEN));
		verify(input, never()).setText(anyString());
	}

	private static boolean contains(BufferedImage image, Color color)
	{
		for (int x = 0; x < image.getWidth(); x++)
			for (int y = 0; y < image.getHeight(); y++)
				if (image.getRGB(x, y) == color.getRGB())
					return true;
		return false;
	}

	private static final class Fixture
	{
		final Client client = mock(Client.class);
		final OverlayConfig config = new OverlayConfig();
		final DynamicChatOverlay overlay;

		final net.runelite.client.config.ChatColorConfig colors = mock(net.runelite.client.config.ChatColorConfig.class);

		Fixture()
		{
			when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
			Player player = mock(Player.class);
			when(player.getName()).thenReturn("Alice");
			when(client.getLocalPlayer()).thenReturn(player);
			config.setShowInputPreview(true);
			config.setAlwaysVisible(true);
			config.setDynamicHeight(true);
			config.setWidgetWidth(280);
			config.getTextSettings().setChannelColor(1, Color.CYAN);
			ImprovedChatPlugin plugin = mock(ImprovedChatPlugin.class);
			when(plugin.getMessagesForOverlay(config)).thenReturn(Collections.emptyList());
			overlay = new DynamicChatOverlay(plugin, new ImprovedChatConfig()
			{
			}, client, colors, new ClanChatPresentationService(), config);
		}

		BufferedImage render(String typed)
		{
			when(client.getVarcStrValue(VarClientID.CHATINPUT)).thenReturn(typed);
			BufferedImage image = new BufferedImage(320, 48, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = image.createGraphics();
			Rectangle clip = new Rectangle(0, 0, 320, 48);
			g.setClip(clip);
			try
			{
				overlay.render(g);
				assertEquals(clip, g.getClip().getBounds());
			}
			finally
			{
				g.dispose();
			}
			return image;
		}
	}
}
