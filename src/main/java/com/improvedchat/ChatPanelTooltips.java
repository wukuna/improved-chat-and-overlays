package com.improvedchat;

final class ChatPanelTooltips
{
	static String tooltipFor(String name)
	{
		if (name.endsWith(" mode") && !name.equals("Filter mode") && !name.equals("Custom filter mode"))
			return "Static uses one color; Duo Cycle blends two colors together; Duo Wave moves them across the surface. RGB modes use the full spectrum.";
		if (name.startsWith("Pulse "))
			return "Fade this part of the overlay out and back in repeatedly, independently of message alerts.";
		if (name.endsWith(" pulse (sec)"))
			return "Seconds for one complete fade-out and fade-in.";
		if (name.endsWith(" cycle (sec)"))
			return "Seconds for one complete color cycle or wave.";
		switch (name)
		{
			case "Show selected chat":
				return "Follow the dock in this overlay only. Turn off to restore its saved channels.";
			case "Show unread counts":
				return "Count new messages on the other buttons until you select them.";
			case "Text color source":
				return "Keep original message colors, use channel palette colors, or choose one custom color.";
			case "Custom timestamp color":
				return "Give timestamps their own static color. Animated timestamp modes always use their own settings.";
			case "TIMESTAMP COLORS":
				return "Timestamp color and pulse, independent of message text.";
			case "BORDER":
				return "Frame color, animation, pulse and thickness.";
			case "BACKGROUND":
				return "Background color and opacity.";
			case "Name":
				return "Name this overlay in the editor and overlay menu.";
			case "Enabled":
				return "Show this overlay when it has matching messages.";
			case "Visible lines":
				return "Number of message lines visible at once. Scroll to read the rest of the history.";
			case "Max Messages":
				return "Maximum recent messages shown when scroll history is disabled.";
			case "Scroll history":
				return "Read session history with the mouse wheel. Messages stay visible without fading. Right-click Latest to return to new messages.";
			case "History messages":
				return "Maximum matching messages available from the shared session history (up to 5,000 captured messages). Nothing is saved to disk.";
			case "Text Font":
				return "Font used for every message in this overlay.";
			case "Line spacing (px)":
				return "0 = compact; 2 = default. Applies to messages and input preview.";
			case "Text Alignment":
				return "Align message lines inside the overlay width.";
			case "Bold":
				return "Use the bold version of the selected font.";
			case "Timestamps":
				return "Prefix messages with a clock time or their age. Choose the style below.";
			case "Timestamp style":
				return "Clock time uses the configured time format. Time ago updates as messages age: 01s, 30s, 20m, 02h, 99h; hidden at 100 hours.";
			case "Width (px)":
				return "Width of this overlay in game pixels; long lines wrap.";
			case "Padding X":
				return "Space inside the left/right border. Borders and rounded corners keep at least 3 pixels clear.";
			case "Padding Y":
				return "Space inside the top/bottom border. Borders and rounded corners keep at least 3 pixels clear.";
			case "Background":
				return "Draw the overlay background. In Alerts, flash it for matching messages.";
			case "Background Color":
				return "Background tint. Opacity controls its transparency.";
			case "Border":
				return "Draw the frame. In Alerts, flash it for matching messages.";
			case "Border Thickness":
				return "Frame line width in pixels.";
			case "Rounded corners":
				return "Round the background and frame, including RGB and flashing borders.";
			case "RGB spread":
				return "How static rainbow colors are distributed across the message.";
			case "RGB highlight rules":
				return "Apply RGB only to matching message bodies. For every message, use Text mode.";
			case "Highlight effect":
				return "RGB effect used by matching phrases; overlay default follows Text mode.";
			case "Solid color rules":
				return "Apply palette colors to matching message bodies.";
			case "Include player chat":
				return "Also apply solid-color rules to player messages.";
			case "Mode":
				return "Where this overlay is anchored. Free placement uses RuneLite overlay dragging.";
			case "X Offset":
				return "Horizontal distance from the player anchor.";
			case "Y Offset":
				return "Vertical distance from the player anchor.";
			case "Show Clan Rank Icons":
				return "Display known clan ranks beside message senders.";
			case "Show Offline Status":
				return "Mark clan members who are currently offline.";
			case "Show Offline Icon":
				return "Add an offline marker beside the sender.";
			case "Color Offline Names":
				return "Use a separate name color for offline clan members.";
			case "Offline Color":
				return "Name color for offline clan members.";
			case "Flash":
				return "Pulse selected parts of the overlay for new matching messages.";
			case "Trigger":
				return "Which messages start the overlay flash.";
			case "Flash While Focused":
				return "Allow flashing even while RuneLite has focus.";
			case "Stop":
				return "When an active flash should end.";
			case "Duration (sec)":
				return "How long flashing can continue after a trigger.";
			case "Speed":
				return "Speed of the flash pulse.";
			case "Message":
				return "Pulse the message text when a flash is triggered.";
			case "Growth direction":
				return "Up keeps the bottom edge fixed. Down keeps the top edge fixed.";
			case "Dynamic Height":
				return "Shrink the overlay as messages fade instead of reserving empty rows.";
			case "Hide Duplicate Count":
				return "Hide the repeated-message count suffix.";
			case "Input Preview":
				return "Display the text you are typing. Long lines scroll behind your name to keep the newest text visible.";
			case "Use this replacement":
				return "Enable this display-only replacement rule.";
			case "Test message text":
				return "Sample text to test your replacement rules without sending chat.";
			case "Customize Notification":
				return "Override RuneLite notification preferences for this overlay only.";
			case "Notify While Focused":
				return "Send notifications even when RuneLite has focus.";
			case "Volume (%)":
				return "Notification sound volume; 0 is silent.";
			case "Request Focus":
				return "RuneLite notification focus preference.";
			case "Window Flash":
				return "RuneLite notification flashing preference.";
			case "Flash Color":
				return "Color used for the notification flash.";
			case "Timeout (ms)":
				return "Notification lifetime in milliseconds; 0 uses RuneLite behavior.";
			case "Chatbox Notification":
				return "Also add the notification to the native chatbox.";
			case "Use RuneLite Chat Filter":
				return "Use the enabled RuneLite Chat Filter for this overlay.";
			case "Filter mode":
			case "Custom filter mode":
				return "Show or hide messages matching the custom rules.";
			case "Settings":
				return "Open this plugin's RuneLite settings.";
			case "+ New":
				return "Create another overlay with its own messages, appearance and alerts.";
			case "Preview":
				return "Show sample messages in this overlay without sending chat.";
			case "Duplicate":
				return "Copy this overlay and its saved settings.";
			case "Delete":
				return "Remove this overlay and its saved settings.";
			case "Notify For":
				return "Choose which incoming messages trigger a notification.";
			case "Desktop Notification":
				return "Show the notification using RuneLite's desktop notification support.";
			case "Sound":
				return "Select the RuneLite notification sound for this overlay.";
			case "Test player name":
				return "Sample sender for testing the custom filter; nothing is sent.";
			case "Test message":
				return "Sample message body for testing the custom filter; nothing is sent.";
			case "TEST CUSTOM RULES":
				return "Check whether the sample sender and message pass this overlay's custom filter.";
			case "REMOVE REPLACEMENT":
				return "Delete this display-only replacement rule.";
			case "+ ADD REPLACEMENT":
				return "Add another original-message and replacement pair.";
			case "TEST REPLACEMENTS":
				return "Show how the sample message would look with these replacement rules.";
			case "RULE PALETTE":
				return "Expand the nine colors referenced by solid-color rules.";
			case "Specific Message Highlighting":
				return "Choose solid or animated colors for matching messages.";
			case "TEXT":
				return "Font, size, alignment and timestamps.";
			case "TEXT COLORS":
				return "Message colors, two-color and RGB modes, and an optional pulse.";
			case "FRAME":
				return "Width, spacing and rounded corners.";
			case "POSITION":
				return "Choose an anchor and placement offsets.";
			case "PALETTE COLORS":
				return "Fallback colors for each message channel.";
			case "MESSAGES & VISIBILITY":
				return "Select which messages appear and when the overlay is visible.";
			case "MESSAGE FILTERING":
				return "Filter this overlay by message content or player name.";
			case "CLAN DISPLAY":
				return "Clan rank and offline sender presentation.";
			case "LAYOUT & INPUT":
				return "Height, repeated-message counts and typing preview.";
			case "OVERLAY FLASH":
				return "Choose which new messages flash and which parts of the overlay pulse.";
			case "Show channel names":
				return "Show the [channel] prefix for clan and friends chat in this overlay.";
			case "Show overlay":
				return "Empty overlays stay hidden. Preview shows sample messages.";
			case "Fade (sec)":
				return "Seconds before messages fade. Zero or Scroll history keeps messages visible.";
			case "Message Types":
				return "Choose the channels and message types to display.";
			case "Color palette":
				return "Automatic follows RuneLite's current chatbox mode. Explicit palettes stay fixed. Used with the Message colors source.";
			case "Font size (px)":
				return "Set this overlay’s text size. Message icons scale with the text.";
			case "Opacity (%)":
				return "100% is solid. Turn Background off for full transparency.";
			case "Enable Notifications":
				return "Use RuneLite notification preferences unless Customize Notification is enabled.";
			case "Sound Filename":
				return "WAV filename in RuneLite's notifications folder. Blank uses the default.";
			case "Allow rule overrides":
				return "Matching highlight rules take priority over text overrides and effects.";
			case "Color rules":
				return "One phrase::1 through phrase::9 per line; optional ::flash. Supports regex:.";
			case "RGB patterns":
				return "One phrase per line, or regex:pattern. Invalid expressions are ignored.";
			case "Enable message replacer (Beta)":
				return "Replace displayed overlay text only. Original chat, filters and alerts stay unchanged.";
			case "Original message":
				return "First matching enabled rule wins; ignores case and chat colors.";
			case "Show instead":
				return "Fill both fields to activate this replacement.";
			case "Words or phrases":
				return "Separate phrases with commas. Matching ignores case.";
			case "Regular expressions":
				return "One expression per line, for example ^You have .* coins$.";
			case "Player names":
				return "One name fragment per line. Use regex:^Alice$ for an exact match.";
			default:
				if (name.startsWith("Rule color "))
					return "Palette color referenced by this number in solid-color rules.";
				if (java.util.Arrays.asList("Game", "Public", "Private", "Friends chat", "Clan", "Guest clan", "GIM",
						"Trade", "Challenge", "Did you know", "Broadcast", "Autochat").contains(name))
					return "Fallback color for this channel when not using a RuneLite palette or text effect.";
				return "Configure " + name.toLowerCase(java.util.Locale.ROOT)
						+ " for this overlay. Changes save automatically.";
		}
	}
}
