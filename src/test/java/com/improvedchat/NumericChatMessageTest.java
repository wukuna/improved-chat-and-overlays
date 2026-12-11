package com.improvedchat;

import com.improvedchat.model.FontSize;
import com.improvedchat.overlay.ChatRenderUtils;
import com.improvedchat.overlay.OverlayMessageStore;
import com.improvedchat.overlay.TextSegment;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import org.junit.Test;

import static org.junit.Assert.*;

public class NumericChatMessageTest
{

	@Test
	public void killCountKeepsItsNumberAndHighlight()
	{
		assertEquals("Your Cerberus kill count is: <col=ff0000>1,234</col>.",
			ChatDisplayText.normalize(ChatMessageType.GAMEMESSAGE,
				"<int_0=1234>Your Cerberus kill count is: <col=ff0000><int_0:spacer></col>."));
	}

	@Test
	public void lootValueSupportsAmountsAboveTheIntegerLimit()
	{
		assertEquals("Value: 3,000,000,000 gp (3000000000).", ChatDisplayText.expandTemplates(
			"<long_value=3000000000>Value: <long_value:spacer> gp (<long_value>)."));
	}

	@Test
	public void numericAndStringDefinitionsRemainIndependent()
	{
		assertEquals("Cerberus: 1,234 / 0 / -1,234 / 9", ChatDisplayText.expandTemplates(
			"<str_boss=Cerberus><int_count=1234><int_zero=0><long_loss=-1234>"
				+ "<str_boss>: <int_count:spacer> / <int_zero:spacer> / <long_loss:spacer>"
				+ "<int_count=9> / <int_count>"));
		assertEquals("", ChatDisplayText.expandTemplates("<int_count>"));
	}

	@Test
	public void malformedNumberDoesNotBreakTheRestOfTheMessage()
	{
		assertEquals("Value: unknown.", ChatDisplayText.expandTemplates(
			"<int_value=unknown>Value: <int_value:spacer>."));
	}

	@Test
	public void captureAndRenderingKeepNumbersWithContextualColorsOnOrOff()
	{
		OverlayMessageStore messages = new OverlayMessageStore();
		ChatMessageIngestor ingestor = new ChatMessageIngestor(messages, Collections.emptyMap());
		ingestor.accept(new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "",
			"<int_0=1234>Your Cerberus kill count is: <col=ff0000><int_0:spacer></col>.", "", 0),
			null, () -> false, message -> {});
		assertEquals(1, messages.size());
		Graphics2D graphics = new BufferedImage(300, 100, BufferedImage.TYPE_INT_ARGB).createGraphics();
		try
		{
			for (boolean contextual : new boolean[] {true, false})
			{
				List<TextSegment> segments = ChatRenderUtils.parseTextWithColoursAndIcons(
					messages.get(0).getMessage(), graphics.getFontMetrics(), null, contextual,
					Color.WHITE, FontSize.REGULAR, null);
				assertEquals("Your Cerberus kill count is: 1,234.", segments.stream()
					.map(segment -> segment.text).collect(Collectors.joining()));
				assertEquals(contextual ? Color.RED : Color.WHITE,
					segments.stream().filter(segment -> segment.text.equals("1,234")).findFirst().get().color);
			}
		}
		finally
		{
			graphics.dispose();
		}
	}
}
