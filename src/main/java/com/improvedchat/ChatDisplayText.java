package com.improvedchat;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;

public final class ChatDisplayText
{
	private static final Pattern TEMPLATE = Pattern.compile("<((?:str|int|long)_[A-Za-z0-9_]+)(?::(spacer))?(?:=([^<>]*))?>");

	private ChatDisplayText()
	{
	}

	public static String normalize(ChatMessageType type, String text)
	{
		if (text == null)
			return "";
		if (type == ChatMessageType.CLAN_GIM_CHAT && text.startsWith("|"))
			text = text.substring(1);
		else if (type == ChatMessageType.GAMEMESSAGE || type == ChatMessageType.CLAN_MESSAGE
				|| type == ChatMessageType.CLAN_GIM_MESSAGE)
		{
			if (type == ChatMessageType.CLAN_GIM_MESSAGE && text.startsWith("|"))
				text = text.substring(1);
			int pipe = text.indexOf('|');
			if (pipe >= 0)
				text = text.substring(pipe + 1);
		}
		else if (type == ChatMessageType.BROADCAST)
		{
			int pipe = text.indexOf('|');
			if (pipe >= 0)
				text = text.substring(0, pipe);
		}
		return expandTemplates(text);
	}

	public static String expandTemplates(String text)
	{
		Map<String, String> values = new HashMap<>();
		Matcher matcher = TEMPLATE.matcher(text);
		StringBuffer result = new StringBuffer();
		while (matcher.find())
		{
			String name = matcher.group(1);
			String value = matcher.group(3);
			if (value != null)
			{
				values.put(name, value);
				value = "";
			}
			else
			{
				value = values.getOrDefault(name, "");
				if (matcher.group(2) != null && !name.startsWith("str_"))
					value = formatNumber(value);
			}
			matcher.appendReplacement(result, Matcher.quoteReplacement(value));
		}
		matcher.appendTail(result);
		return result.toString();
	}

	private static String formatNumber(String value)
	{
		try
		{
			return NumberFormat.getIntegerInstance(Locale.ENGLISH).format(Long.parseLong(value));
		}
		catch (NumberFormatException ignored)
		{
			return value;
		}
	}
}
