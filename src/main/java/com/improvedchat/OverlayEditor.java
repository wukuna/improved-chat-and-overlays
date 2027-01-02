package com.improvedchat;

import com.improvedchat.model.FontSize;
import com.improvedchat.model.AttentionSpeed;
import com.improvedchat.model.AttentionStopMode;
import com.improvedchat.model.AttentionTrigger;
import com.improvedchat.model.BorderThickness;
import com.improvedchat.model.AnimatedTextStyle;
import com.improvedchat.overlay.OverlayColorSettings;
import com.improvedchat.model.MessageCategory;
import com.improvedchat.model.PlacementMode;
import com.improvedchat.model.TextAlignment;
import com.improvedchat.model.TimestampStyle;
import com.improvedchat.overlay.OverlayConfig;
import com.improvedchat.overlay.OverlayTextSample;
import com.improvedchat.overlay.OverlayFilterMode;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JOptionPane;
import javax.swing.UIManager;
import com.improvedchat.overlay.OverlayMessageFilter;
import com.improvedchat.model.OverlayMessage;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import net.runelite.api.ChatMessageType;
import net.runelite.client.config.Notification;
import net.runelite.client.config.NotificationSound;
import net.runelite.client.config.RequestFocusType;
import net.runelite.client.config.FlashNotification;
import static com.improvedchat.ChatPanelComponents.*;
import static com.improvedchat.ChatPanelTooltips.tooltipFor;

final class OverlayEditor
{
	private static final String[] FONT_FAMILIES = { "RuneScape", "Arial", "Verdana", "Tahoma", "Segoe UI", "Georgia",
			"Courier New" };
	private static final PlacementMode[] PLACEMENT_MODES = { PlacementMode.FREE, PlacementMode.BELOW_PLAYER,
			PlacementMode.ABOVE_PLAYER };

	interface Actions
	{
		void save();

		void rebuild();

		void open(String id);

		void delete(OverlayConfig overlay);
	}

	private final ImprovedChatPlugin plugin;
	private final ChatPanelComponents components;
	private final Component dialogParent;
	private final Actions actions;
	private final Map<String, Boolean> openSections = new HashMap<>();
	private final Map<String, Integer> selectedTabs = new HashMap<>();

	OverlayEditor(ImprovedChatPlugin plugin, ChatPanelComponents components, Component dialogParent, Actions actions)
	{
		this.plugin = plugin;
		this.components = components;
		this.dialogParent = dialogParent;
		this.actions = actions;
	}

	Component build(OverlayConfig oc)
	{
		WidthTrackingPanel body = verticalPage();

		JPanel messages = panel(CARD);
		messages.setLayout(new BoxLayout(messages, BoxLayout.Y_AXIS));
		JPanel looks = panel(CARD);
		looks.setLayout(new BoxLayout(looks, BoxLayout.Y_AXIS));
		JPanel colors = panel(CARD);
		colors.setLayout(new BoxLayout(colors, BoxLayout.Y_AXIS));
		JPanel alerts = panel(CARD);
		alerts.setLayout(new BoxLayout(alerts, BoxLayout.Y_AXIS));
		JButton preview = button("Preview");
		preview.setToolTipText("Show sample messages for 10 seconds while logged in.");
		preview.addActionListener(e -> plugin.previewOverlay(oc));
		JPanel editorHeader = panel(BG);
		editorHeader.setLayout(new BorderLayout(4, 0));
		editorHeader.add(pageTitle(oc.getName()), BorderLayout.CENTER);
		editorHeader.add(preview, BorderLayout.EAST);
		editorHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 29));
		body.add(editorHeader);

		addVisibilityControls(messages, oc);

		addTextAndFrameControls(looks, oc);

		addFrameColors(colors, oc);

		addPositionControls(looks, oc);

		addFilterAndClanControls(messages, oc);

		addTextColors(colors, oc);
		addInputColors(colors, oc);

		addAlertControls(alerts, oc);

		addLayoutInputControls(looks, oc);

		body.add(Box.createVerticalStrut(8));

		colors.add(buildHighlights(oc));
		messages.add(buildReplacements(oc));
		JTabbedPane tabs = new JTabbedPane()
		{
			@Override
			public Dimension getPreferredSize()
			{
				Component active = getSelectedComponent();
				int rows = getUI() == null ? 1 : Math.max(1, getUI().getTabRunCount(this));
				int headerHeight = Math.max(35, rows * (getFontMetrics(getFont()).getHeight() + 10) + 6);
				return new Dimension(0,
						active == null ? headerHeight : active.getPreferredSize().height + headerHeight);
			}

			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}
		};
		SidebarStyle.tabs(tabs);
		alignStackChildren(messages);
		alignStackChildren(looks);
		alignStackChildren(colors);
		alignStackChildren(alerts);
		tabs.addTab("Messages", messages);
		tabs.addTab("Style", looks);
		tabs.addTab("Colors", colors);
		tabs.addTab("Alerts", alerts);
		tabs.setSelectedIndex(selectedTabs.getOrDefault(oc.getId(), 0));
		tabs.addChangeListener(e ->
		{
			selectedTabs.put(oc.getId(), tabs.getSelectedIndex());
			body.revalidate();
			body.repaint();
		});
		body.add(tabs);
		JButton duplicate = button("Duplicate");
		duplicate.setAlignmentX(Component.LEFT_ALIGNMENT);
		duplicate.addActionListener(e ->
		{
			actions.open(plugin.duplicateOverlay(oc).getId());
		});
		JPanel footer = panel(BG);
		footer.setLayout(new java.awt.GridLayout(1, 2, 6, 0));
		footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 29));
		footer.add(duplicate);
		JButton delete = button("Delete");
		delete.setForeground(DANGER);
		delete.setAlignmentX(Component.LEFT_ALIGNMENT);
		delete.addActionListener(e ->
		{
			if (JOptionPane.showConfirmDialog(dialogParent,
					components.help("Delete “" + oc.getName() + "”? This removes its saved settings."),
					"Delete overlay", JOptionPane.OK_CANCEL_OPTION,
					JOptionPane.WARNING_MESSAGE) != JOptionPane.OK_OPTION)
				return;
			actions.delete(oc);
		});
		footer.add(delete);
		body.add(Box.createVerticalStrut(6));
		body.add(footer);
		body.add(Box.createVerticalGlue());
		return body;
	}

	private void addVisibilityControls(JPanel messages, OverlayConfig oc)
	{
		Component fadeControl = spinnerRow("Fade (sec)", oc.getFadeOutDuration(), 0, 300, 1, v ->
		{
			oc.setFadeOutDuration(v);
			actions.save();
		});
		messages.add(accordion(oc, "general", "MESSAGES & VISIBILITY", true, textFieldRow("Name", oc.getName(), v ->
		{
			oc.setName(v);
			actions.save();
		}), checkRow("Enabled", oc.isShow(), v ->
		{
			oc.setShow(v);
			actions.save();
			actions.rebuild();
		}), overlayHotkeyRow(oc),
				comboRow("Show overlay", new String[] { "With chatbox hidden", "With chatbox open or hidden" },
						oc.isAlwaysVisible() ? "With chatbox open or hidden" : "With chatbox hidden", v ->
						{
							oc.setAlwaysVisible("With chatbox open or hidden".equals(v));
							actions.save();
						}),
				messageTypesRow(oc), messageSelectionHelp(oc),
				checkRow("Show channel names", plugin.showChannelNames(oc), v ->
				{
					oc.setShowChannelNames(v);
					actions.save();
				}),
				spinnerRow(oc.isScrollHistory() ? "Visible lines" : "Max Messages", oc.getMaxMessages(), 1, 20, 1, v ->
				{
					oc.setMaxMessages(v);
					actions.save();
				}), fadeControl));

		JPanel history = panel(CARD);
		history.setLayout(new BoxLayout(history, BoxLayout.Y_AXIS));
		history.add(checkRow("Scroll history", oc.isScrollHistory(), v ->
		{
			oc.setScrollHistory(v);
			actions.save();
			actions.rebuild();
		}));
		if (oc.isScrollHistory())
		{
			history.add(spinnerRow("History messages", oc.getHistoryLimit(), 200, 5000, 100, v ->
			{
				oc.setHistoryLimit(v);
				actions.save();
			}));
			history.add(components.help(
					"Scroll to read older messages. Right-click Latest to return. Scroll history pauses Fade (sec)."));
		}
		messages.add(accordionPanel(oc, "history", "SESSION HISTORY", true, history));
	}

	private void addTextAndFrameControls(JPanel looks, OverlayConfig oc)
	{
		JPanel appearance = panel(CARD);
		appearance.setLayout(new BoxLayout(appearance, BoxLayout.Y_AXIS));
		OverlayTextSample sample = new OverlayTextSample(oc);
		appearance.add(sample);
		appearance.add(spinnerRow("Font size (px)", oc.getFontSize().getPixels(oc.getFontFamily()),
				FontSize.MIN, FontSize.MAX, 1, v ->
				{
					oc.setFontSize(FontSize.pixels(v));
					actions.save();
					sample.revalidate();
					sample.repaint();
				}));
		appearance.add(comboRow("Text Font", FONT_FAMILIES, oc.getFontFamily(), v ->
		{
			int size = oc.getFontSize().getPixels(oc.getFontFamily());
			oc.setFontFamily(v);
			oc.setFontSize(FontSize.pixels(size));
			actions.save();
			sample.revalidate();
			sample.repaint();
		}));
		appearance.add(spinnerRow("Line spacing (px)", oc.getLineSpacing(), 0, 12, 1, v ->
		{
			oc.setLineSpacing(v);
			actions.save();
			sample.revalidate();
			sample.repaint();
		}));
		appearance.add(comboRow("Text Alignment", TextAlignment.values(), oc.getTextAlignment(), v ->
		{
			oc.setTextAlignment(v);
			actions.save();
			sample.revalidate();
			sample.repaint();
		}));
		appearance.add(checkRow("Bold", oc.isBoldText(), v ->
		{
			oc.setBoldText(v);
			actions.save();
			sample.revalidate();
			sample.repaint();
		}));
		JButton reset = button("Reset size");
		reset.setToolTipText("Restore 16 px without changing the rest of this overlay.");
		reset.addActionListener(e ->
		{
			oc.setFontSize(FontSize.REGULAR);
			actions.save();
			actions.rebuild();
		});
		JButton copy = button("Copy from…");
		copy.setToolTipText("Copy font, size, bold, spacing and alignment from another overlay.");
		copy.setEnabled(plugin.getOverlayConfigs().size() > 1);
		copy.addActionListener(e -> textStyleSources(oc).show(copy, 0, copy.getHeight()));
		JPanel tools = panel(CARD);
		tools.setLayout(new java.awt.GridLayout(1, 2, 4, 0));
		tools.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		tools.setAlignmentX(Component.LEFT_ALIGNMENT);
		tools.add(reset);
		tools.add(copy);
		appearance.add(tools);
		appearance.add(checkRow("Timestamps", oc.isShowTimestamp(), v ->
		{
			oc.setShowTimestamp(v);
			actions.save();
		}));
		appearance.add(comboRow("Timestamp style", TimestampStyle.values(), oc.getTimestampStyle(), v ->
		{
			oc.setTimestampStyle(v);
			actions.save();
		}));
		looks.add(accordionPanel(oc, "appearance", "TEXT", true, appearance));
		JPanel frame = panel(CARD);
		frame.setLayout(new BoxLayout(frame, BoxLayout.Y_AXIS));
		frame.add(spinnerRow("Width (px)", plugin.getOverlayWidth(oc), 150, Math.max(1024, plugin.getOverlayWidth(oc)),
				8, v -> plugin.setOverlayWidth(oc, v)));
		frame.add(spinnerRow("Padding X", oc.getPaddingHorizontal(), 0, 50, 1, v ->
		{
			oc.setPaddingHorizontal(v);
			actions.save();
		}));
		frame.add(spinnerRow("Padding Y", oc.getPaddingVertical(), 0, 50, 1, v ->
		{
			oc.setPaddingVertical(v);
			actions.save();
		}));
		frame.add(checkRow("Rounded corners", oc.isRoundedCorners(), v ->
		{
			oc.setRoundedCorners(v);
			actions.save();
		}));
		looks.add(accordionPanel(oc, "frame", "FRAME", false, frame));
	}

	JPopupMenu textStyleSources(OverlayConfig target)
	{
		JPopupMenu menu = new JPopupMenu();
		for (OverlayConfig source : plugin.getOverlayConfigs())
		{
			if (source == target)
				continue;
			JMenuItem item = new JMenuItem(source.getName());
			item.addActionListener(e ->
			{
				if (!plugin.getOverlayConfigs().contains(target) || !plugin.getOverlayConfigs().contains(source))
					return;
				target.copyTextStyleFrom(source);
				actions.save();
				actions.rebuild();
			});
			menu.add(item);
		}
		return menu;
	}

	private void addFrameColors(JPanel colors, OverlayConfig oc)
	{
		JPanel border = panel(CARD);
		border.setLayout(new BoxLayout(border, BoxLayout.Y_AXIS));
		border.add(checkRow("Border", oc.isBorderEnabled(), v ->
		{
			oc.setBorderEnabled(v);
			actions.save();
			actions.rebuild();
		}));
		if (oc.isBorderEnabled())
		{
			addColorControls(border, "Border", oc.getBorderColors(), () ->
			{
			}, true);
			border.add(comboRow("Border Thickness", BorderThickness.values(), oc.getBorderThickness(), v ->
			{
				oc.setBorderThickness(v);
				actions.save();
			}));
		}
		colors.add(accordionPanel(oc, "borderColors", "BORDER", true, border));
		JPanel background = panel(CARD);
		background.setLayout(new BoxLayout(background, BoxLayout.Y_AXIS));
		background.add(checkRow("Background", oc.isBackgroundEnabled(), v ->
		{
			oc.setBackgroundEnabled(v);
			actions.save();
			actions.rebuild();
		}));
		if (oc.isBackgroundEnabled() && oc.getBackgroundImage().isEmpty())
		{
			background.add(checkRow("Use RuneLite background", oc.isUseRuneLiteBackground(), v ->
			{
				oc.setUseRuneLiteBackground(v);
				actions.save();
				actions.rebuild();
			}));
		}
		if (oc.isBackgroundEnabled() && oc.getBackgroundImage().isEmpty() && !oc.isUseRuneLiteBackground())
		{
			background.add(colorRow("Background Color", oc.getBackgroundColour(), v ->
			{
				int a = oc.getBackgroundColour().getAlpha();
				Color c = new Color(v.getRed(), v.getGreen(), v.getBlue(), a);
				oc.setBackgroundColour(c);
				actions.save();
			}));
		}
		if (oc.isBackgroundEnabled() && (!oc.isUseRuneLiteBackground() || !oc.getBackgroundImage().isEmpty()))
		{
			background.add(spinnerRow("Opacity (%)",
					Math.max(1, Math.round(oc.getBackgroundColour().getAlpha() * 100f / 255)), 1, 100, 1, v ->
					{
						Color c = oc.getBackgroundColour();
						oc.setBackgroundColour(
								new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(v * 255f / 100)));
						actions.save();
					}));
		}
		boolean hasImage = !oc.getBackgroundImage().isEmpty();
		JButton chooseImage = button(
				plugin.isBackgroundImageLoading() ? "Loading image…" : hasImage ? "Replace image" : "Choose image");
		chooseImage.setEnabled(!plugin.isBackgroundImageLoading());
		chooseImage.setToolTipText(
				"Choose a PNG, JPEG or animated GIF. Still images keep their original detail. Replace an older blurry image to reload its original. The image fills the overlay using its background opacity.");
		chooseImage.addActionListener(e -> plugin.chooseOverlayBackground(chooseImage, oc));
		background.add(chooseImage);
		if (hasImage)
		{
			background.add(components.help(oc.getBackgroundImageLabel()));
			JButton removeImage = button("Remove image");
			removeImage.addActionListener(e -> plugin.removeOverlayBackground(oc));
			background.add(removeImage);
		}
		String imageStatus = plugin.getBackgroundImageStatus(oc);
		if (imageStatus != null)
			background.add(components.help(imageStatus));
		colors.add(accordionPanel(oc, "backgroundColors", "BACKGROUND", false, background));

		ImprovedChatConfig dockConfig = plugin.getInputDockConfig();
		if (dockConfig != null)
		{
			JPanel buttons = panel(CARD);
			buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));
			buttons.add(components.help("Shared by the floating input dock and all attached input buttons."));
			buttons.add(checkRow("Use RuneLite background", dockConfig.inputDockButtonBackground() == null, v ->
			{
				plugin.setInputDockSetting("inputDockButtonBackground", v ? null : plugin.getOverlayBackgroundColor());
				actions.rebuild();
			}));
			if (dockConfig.inputDockButtonBackground() != null)
				buttons.add(colorRow("Button background", dockConfig.inputDockButtonBackground(),
					value -> plugin.setInputDockSetting("inputDockButtonBackground", value)));
			buttons.add(colorRow("Button border", dockConfig.inputDockButtonBorder(),
					value -> plugin.setInputDockSetting("inputDockButtonBorder", value)));
			buttons.add(colorRow("Selected border", dockConfig.inputDockSelectedBorder(),
					value -> plugin.setInputDockSetting("inputDockSelectedBorder", value)));
			buttons.add(colorRow("Text and icons", dockConfig.inputDockButtonForeground(),
					value -> plugin.setInputDockSetting("inputDockButtonForeground", value)));
			buttons.add(colorRow("Unavailable text/icons", dockConfig.inputDockDisabledForeground(),
					value -> plugin.setInputDockSetting("inputDockDisabledForeground", value)));
			colors.add(accordionPanel(oc, "inputButtonColors", "CHAT INPUT BUTTONS", false, buttons));
		}
	}

	private void addPositionControls(JPanel looks, OverlayConfig oc)
	{
		JPanel positionContent = panel(CARD);
		positionContent.setLayout(new BoxLayout(positionContent, BoxLayout.Y_AXIS));
		positionContent.add(comboRow("Mode", PLACEMENT_MODES, oc.getPlacementMode(), v ->
		{
			oc.setPlacementMode(v);
			actions.save();
			actions.rebuild();
		}));
		if (oc.getPlacementMode() == PlacementMode.ABOVE_PLAYER || oc.getPlacementMode() == PlacementMode.BELOW_PLAYER)
		{
			positionContent.add(spinnerRow("X Offset", oc.getOffsetX(), -500, 500, 1, v ->
			{
				oc.setOffsetX(v);
				actions.save();
			}));
			positionContent.add(spinnerRow("Y Offset", oc.getOffsetY(), -500, 500, 1, v ->
			{
				oc.setOffsetY(v);
				actions.save();
			}));
		}
		if (oc.getPlacementMode() == PlacementMode.FREE)
			positionContent.setToolTipText(plugin.movementHint());
		looks.add(accordionPanel(oc, "position", "POSITION", false, positionContent));
	}

	private void addFilterAndClanControls(JPanel messages, OverlayConfig oc)
	{
		messages.add(accordionPanel(oc, "filtering", "MESSAGE FILTERING", false, buildFiltering(oc)));

		JPanel clanDisplay = panel(CARD);
		clanDisplay.setLayout(new BoxLayout(clanDisplay, BoxLayout.Y_AXIS));
		clanDisplay.add(checkRow("Show Clan Rank Icons", oc.isShowClanRankIcons(), v ->
		{
			oc.setShowClanRankIcons(v);
			actions.save();
		}));
		clanDisplay.add(checkRow("Show Offline Status", oc.isShowOfflineStatus(), v ->
		{
			oc.setShowOfflineStatus(v);
			actions.save();
			actions.rebuild();
		}));
		if (oc.isShowOfflineStatus())
		{
			clanDisplay.add(checkRow("Show Offline Icon", oc.isShowOfflineIcon(), v ->
			{
				oc.setShowOfflineIcon(v);
				actions.save();
			}));
		}
		if (hasClanMessages(oc))
			messages.add(accordionPanel(oc, "clanDisplay", "CLAN DISPLAY", false, clanDisplay));
	}

	private void addInputColors(JPanel colors, OverlayConfig oc)
	{
		if (!oc.isShowInputPreview())
			return;
		JPanel input = panel(CARD);
		input.setLayout(new BoxLayout(input, BoxLayout.Y_AXIS));
		input.add(checkRow("Custom input colors", oc.isCustomInputColors(), enabled ->
		{
			oc.setCustomInputColors(enabled);
			actions.save();
			actions.rebuild();
		}));
		if (oc.isCustomInputColors())
		{
			input.add(colorRow("Username", oc.getInputNameColor(), color ->
			{
				oc.setInputNameColor(color);
				actions.save();
			}));
			input.add(colorRow("Idle prompt", oc.getInputPromptColor(), color ->
			{
				oc.setInputPromptColor(color);
				actions.save();
			}));
			input.add(checkRow("Use channel colors", oc.isInputChannelColor(), enabled ->
			{
				oc.setInputChannelColor(enabled);
				actions.save();
				actions.rebuild();
			}));
			if (!oc.isInputChannelColor())
				input.add(colorRow("Typed text", oc.getInputTextColor(), color ->
				{
					oc.setInputTextColor(color);
					actions.save();
				}));
		}
		colors.add(accordionPanel(oc, "inputColors", "INPUT PREVIEW", false, input), 1);
	}

	private void addTextColors(JPanel colors, OverlayConfig oc)
	{
		JPanel overlayColors = panel(CARD);
		overlayColors.setLayout(new BoxLayout(overlayColors, BoxLayout.Y_AXIS));
		OverlayColorSettings textColors = oc.getTextColors();
		if (textColors.getMode() == AnimatedTextStyle.NORMAL)
		{
			overlayColors.add(
					comboRow("Text color source", new String[] { "Message colors", "Channel palette", "Custom color" },
							oc.isOverlayColorOverrideEnabled() ? "Custom color"
									: oc.isRetainMessageColors() ? "Message colors" : "Channel palette",
							v ->
							{
								oc.setOverlayColorOverrideEnabled("Custom color".equals(v));
								oc.setContextualColours("Message colors".equals(v));
								actions.save();
								actions.rebuild();
							}));
		}
		addColorControls(overlayColors, "Text", textColors, () -> oc.setOverlayColorOverrideEnabled(true),
				oc.isOverlayColorOverrideEnabled());
		if (textColors.getMode() == AnimatedTextStyle.NORMAL && !oc.isOverlayColorOverrideEnabled())
		{
			Component source = comboRow("Color palette", ChatColorSource.values(),
					oc.getTextSettings().chatColorSource(), v ->
					{
						oc.getTextSettings().setSource(v);
						actions.save();
					});
			enableTree(source, oc.isContextualColours());
			overlayColors.add(source);
		}
		JPanel fallback = panel(CARD);
		fallback.setLayout(new BoxLayout(fallback, BoxLayout.Y_AXIS));
		String[] channelNames = { "Game", "Public", "Private", "Friends chat", "Clan", "Guest clan", "GIM", "Trade",
				"Challenge", "Did you know", "Broadcast", "Autochat" };
		for (int i = 0; i < channelNames.length; i++)
		{
			final int index = i;
			fallback.add(colorRow(channelNames[i], oc.getTextSettings().getChannelColor(i), v ->
			{
				oc.getTextSettings().setChannelColor(index, v);
				actions.save();
			}));
		}
		if (textColors.getMode() == AnimatedTextStyle.NORMAL && !oc.isOverlayColorOverrideEnabled())
			overlayColors.add(accordionPanel(oc, "fallbackColors", "PALETTE COLORS", false, fallback));
		if (hasClanMessages(oc) && oc.isShowOfflineStatus())
		{
			overlayColors.add(checkRow("Color Offline Names", oc.isColorOfflineNames(), v ->
			{
				oc.setColorOfflineNames(v);
				actions.save();
				actions.rebuild();
			}));
			if (oc.isColorOfflineNames())
				overlayColors.add(colorRow("Offline Color", oc.getOfflineColor(), v ->
				{
					oc.setOfflineColor(v);
					actions.save();
				}));
		}
		colors.add(accordionPanel(oc, "overlayColors", "TEXT COLORS", true, overlayColors), 0);
		JPanel timestamps = panel(CARD);
		timestamps.setLayout(new BoxLayout(timestamps, BoxLayout.Y_AXIS));
		if (oc.getTimestampColors().getMode() == AnimatedTextStyle.NORMAL)
		{
			timestamps.add(checkRow("Custom timestamp color", oc.isTimestampColorOverride(), v ->
			{
				oc.setTimestampColorOverride(v);
				actions.save();
				actions.rebuild();
			}));
		}
		addColorControls(timestamps, "Timestamp", oc.getTimestampColors(), () -> oc.setTimestampColorOverride(true),
				oc.isTimestampColorOverride());
		colors.add(accordionPanel(oc, "timestampColors", "TIMESTAMP COLORS", true, timestamps), 1);
	}

	private void addAlertControls(JPanel alerts, OverlayConfig oc)
	{
		alerts.add(notificationControls(oc));

		JPanel attention = panel(CARD);
		attention.setLayout(new BoxLayout(attention, BoxLayout.Y_AXIS));
		attention.add(checkRow("Flash", oc.isFlashEnabled(), v ->
		{
			oc.setFlashEnabled(v);
			actions.save();
			actions.rebuild();
		}));
		if (oc.isFlashEnabled())
		{
			attention.add(comboRow("Trigger", AttentionTrigger.values(), oc.getAttentionTrigger(), v ->
			{
				oc.setAttentionTrigger(v);
				actions.save();
			}));
			attention.add(checkRow("Flash While Focused", oc.isFlashWhileFocused(), v ->
			{
				oc.setFlashWhileFocused(v);
				actions.save();
			}));
			attention.add(comboRow("Stop", AttentionStopMode.values(), oc.getAttentionStopMode(), v ->
			{
				oc.setAttentionStopMode(v);
				actions.save();
			}));
			attention.add(spinnerRow("Duration (sec)", oc.getFlashDurationSeconds(), 1, 60, 1, v ->
			{
				oc.setFlashDurationSeconds(v);
				actions.save();
			}));
			attention.add(comboRow("Speed", AttentionSpeed.values(), oc.getAttentionSpeed(), v ->
			{
				oc.setAttentionSpeed(v);
				actions.save();
			}));
			attention.add(checkRow("Message", oc.isFlashMessage(), v ->
			{
				oc.setFlashMessage(v);
				actions.save();
			}));
			attention.add(checkRow("Border", oc.isFlashBorder(), v ->
			{
				oc.setFlashBorder(v);
				actions.save();
			}));
			attention.add(checkRow("Background", oc.isFlashBackground(), v ->
			{
				oc.setFlashBackground(v);
				actions.save();
			}));
		}
		alerts.add(accordionPanel(oc, "attention", "OVERLAY FLASH", false, attention));
	}

	private void addLayoutInputControls(JPanel looks, OverlayConfig oc)
	{
		looks.add(
				accordion(oc, "advanced", "LAYOUT & INPUT", false, checkRow("Dynamic Height", oc.isDynamicHeight(), v ->
				{
					oc.setDynamicHeight(v);
					actions.save();
					actions.rebuild();
				}), growthDirection(oc), checkRow("Hide Duplicate Count", oc.isHideDuplicateCount(), v ->
				{
					oc.setHideDuplicateCount(v);
					actions.save();
				}), checkRow("Input Preview", oc.isShowInputPreview(), v ->
				{
					oc.setShowInputPreview(v);
					actions.save();
					actions.rebuild();
				}), inputPreviewOption(oc)));
	}

	private JPanel notificationControls(OverlayConfig oc)
	{
		JPanel controls = panel(CARD);
		controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
		Notification notification = oc.getNotification();
		controls.add(checkRow("Enable Notifications", notification.isEnabled(), value ->
		{
			oc.setNotification(oc.getNotification().withEnabled(value));
			actions.save();
			actions.rebuild();
		}));
		if (!notification.isEnabled())
			return controls;
		controls.add(comboRow("Notify For", AttentionTrigger.values(), oc.getNotificationTrigger(), value ->
		{
			oc.setNotificationTrigger(value);
			actions.save();
		}));
		controls.add(checkRow("Customize Notification", notification.isOverride(), value ->
		{
			oc.setNotification(value ? plugin.customizeNotification(oc.getNotification())
					: oc.getNotification().withOverride(false));
			actions.save();
			actions.rebuild();
		}));
		if (!notification.isOverride())
		{
			return controls;
		}
		controls.add(checkRow("Desktop Notification", notification.isTray(),
				value -> updateNotification(oc, n -> n.withTray(value))));
		controls.add(comboRow("Sound", NotificationSound.values(), notification.getSound(), value ->
		{
			updateNotification(oc, n -> n.withSound(value));
			actions.rebuild();
		}));
		if (notification.getSound() == NotificationSound.CUSTOM)
		{
			controls.add(textFieldRow("Sound Filename",
					notification.getSoundName() == null ? "" : notification.getSoundName(),
					value -> updateNotification(oc, n -> n.withSoundName(value))));
		}
		controls.add(spinnerRow("Volume (%)", notification.getVolume(), 0, 100, 5,
				value -> updateNotification(oc, n -> n.withVolume(value))));
		controls.add(checkRow("Notify While Focused", notification.isSendWhenFocused(),
				value -> updateNotification(oc, n -> n.withSendWhenFocused(value))));
		controls.add(comboRow("Request Focus", RequestFocusType.values(), notification.getRequestFocus(),
				value -> updateNotification(oc, n -> n.withRequestFocus(value))));
		controls.add(comboRow("Window Flash", FlashNotification.values(), notification.getFlash(),
				value -> updateNotification(oc, n -> n.withFlash(value))));
		controls.add(colorRow("Flash Color", notification.getFlashColor(),
				value -> updateNotification(oc, n -> n.withFlashColor(value))));
		controls.add(spinnerRow("Timeout (ms)", notification.getTimeout(), 0, Integer.MAX_VALUE, 1000,
				value -> updateNotification(oc, n -> n.withTimeout(value))));
		controls.add(checkRow("Chatbox Notification", notification.isGameMessage(),
				value -> updateNotification(oc, n -> n.withGameMessage(value))));
		return controls;
	}

	private void addColorControls(JPanel content, String target, OverlayColorSettings settings, Runnable useCustomColor,
			boolean customStatic)
	{
		AnimatedTextStyle[] modes = settings.getMode() == AnimatedTextStyle.RGB_STATIC ? AnimatedTextStyle.values()
				: new AnimatedTextStyle[] { AnimatedTextStyle.NORMAL, AnimatedTextStyle.DUO_CYCLE,
						AnimatedTextStyle.DUO_WAVE, AnimatedTextStyle.RGB_CYCLE, AnimatedTextStyle.RGB_WAVE };
		content.add(comboRow(target + " mode", modes, settings.getMode(), v ->
		{
			settings.setMode(v);
			useCustomColor.run();
			actions.save();
			actions.rebuild();
		}));
		if (settings.getMode() == AnimatedTextStyle.NORMAL || settings.isDuo())
		{
			Component primary = colorRow(target + (settings.isDuo() ? " color 1" : " color"), settings.getPrimary(),
					v ->
					{
						Color old = settings.getPrimary();
						settings.setPrimary(new Color(v.getRed(), v.getGreen(), v.getBlue(), old.getAlpha()));
						useCustomColor.run();
						actions.save();
					});
			enableTree(primary, settings.isDuo() || customStatic);
			content.add(primary);
		}
		if (settings.isDuo())
			content.add(colorRow(target + " color 2", settings.getSecondary(), v ->
			{
				settings.setSecondary(v);
				actions.save();
			}));
		if (settings.isAnimated())
			content.add(spinnerRow(target + " cycle (sec)", settings.getCycleSeconds(), 2, 30, 1, v ->
			{
				settings.setCycleSeconds(v);
				actions.save();
			}));
		content.add(checkRow("Pulse " + target.toLowerCase(java.util.Locale.ROOT), settings.isPulse(), v ->
		{
			settings.setPulse(v);
			actions.save();
			actions.rebuild();
		}));
		if (settings.isPulse())
			content.add(spinnerRow(target + " pulse (sec)", settings.getPulseSeconds(), 1, 60, 1, v ->
			{
				settings.setPulseSeconds(v);
				actions.save();
			}));
	}

	private Component buildHighlights(OverlayConfig oc)
	{
		com.improvedchat.overlay.OverlayTextSettings rules = oc.getTextSettings();
		JPanel content = panel(CARD);
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		content.add(checkRow("Allow rule overrides", rules.isHighlightsOverrideDefaults(), v ->
		{
			rules.setHighlightsOverrideDefaults(v);
			actions.save();
		}));
		content.add(checkRow("Solid color rules", rules.enableMessageColorRules(), v ->
		{
			rules.setSolidEnabled(v);
			actions.save();
			actions.rebuild();
		}));
		if (rules.enableMessageColorRules())
		{
			content.add(textAreaRow("Color rules", rules.messageColorRules(), v ->
			{
				rules.setSolidRules(v);
				actions.save();
			}));
			content.add(checkRow("Include player chat", rules.includePlayerChatInColorRules(), v ->
			{
				rules.setIncludePlayer(v);
				actions.save();
			}));
			JPanel palette = panel(CARD);
			palette.setLayout(new BoxLayout(palette, BoxLayout.Y_AXIS));
			for (int i = 0; i < 9; i++)
			{
				final int index = i;
				palette.add(colorRow("Rule color " + (i + 1), rules.getPalette(i), v ->
				{
					rules.setPalette(index, v);
					actions.save();
				}));
			}
			content.add(accordionPanel(oc, "highlightPalette", "RULE PALETTE", false, palette));
		}
		addRgbHighlights(content, oc);
		if (rules.enableOverlayRainbowRules() || oc.getTextColors().getMode() == AnimatedTextStyle.RGB_STATIC
				|| oc.getTimestampColors().getMode() == AnimatedTextStyle.RGB_STATIC)
		{
			content.add(comboRow("RGB spread", RainbowStyle.values(), rules.rainbowStyle(), v ->
			{
				rules.setSpread(v);
				actions.save();
			}));
		}
		return accordionPanel(oc, "highlights", "Specific Message Highlighting", false, content);
	}

	private void addRgbHighlights(JPanel content, OverlayConfig oc)
	{
		com.improvedchat.overlay.OverlayTextSettings rules = oc.getTextSettings();
		content.add(checkRow("RGB highlight rules", rules.enableOverlayRainbowRules(), v ->
		{
			rules.setRainbowEnabled(v);
			actions.save();
			actions.rebuild();
		}));
		if (rules.enableOverlayRainbowRules())
		{
			content.add(textAreaRow("RGB patterns", rules.overlayRainbowRules(), v ->
			{
				rules.setRainbowRules(v);
				actions.save();
			}));
			boolean legacyDuo = oc.isCustomRgbCycle() && rules.getHighlightStyle() == AnimatedTextStyle.RGB_CYCLE;
			String[] effects = legacyDuo
					? new String[] { "Use overlay default", "RGB Static", "RGB cycle", "RGB wave", "Duo Cycle" }
					: new String[] { "Use overlay default", "RGB Static", "RGB cycle", "RGB wave" };
			content.add(comboRow("Highlight effect", effects,
					legacyDuo ? "Duo Cycle"
							: rules.getHighlightStyle() == AnimatedTextStyle.NORMAL ? "Use overlay default"
									: rules.getHighlightStyle().toString(),
					v ->
					{
						if (!"Duo Cycle".equals(v))
						{
							oc.clearLegacyHighlightCycle();
							rules.setHighlightStyle("Use overlay default".equals(v) ? AnimatedTextStyle.NORMAL
									: "RGB Static".equals(v) ? AnimatedTextStyle.RGB_STATIC
											: "RGB cycle".equals(v) ? AnimatedTextStyle.RGB_CYCLE
													: AnimatedTextStyle.RGB_WAVE);
						}
						actions.save();
						actions.rebuild();
					}));
		}
	}

	private Component buildReplacements(OverlayConfig oc)
	{
		JPanel content = panel(CARD);
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		content.add(checkRow("Enable message replacer (Beta)", oc.isMessageReplacerEnabled(), v ->
		{
			oc.setMessageReplacerEnabled(v);
			actions.save();
			actions.rebuild();
		}));
		if (oc.isMessageReplacerEnabled())
		{
			for (com.improvedchat.overlay.OverlayTextReplacement rule : oc.getTextReplacements())
			{
				if (rule == null)
					continue;
				String id = rule.getId();
				JPanel fields = panel(CARD);
				fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
				fields.add(checkRow("Use this replacement", rule.isEnabled(),
						v -> changeReplacement(oc, id, r -> r.withEnabled(v))));
				fields.add(textFieldRow("Original message", rule.getOriginal(),
						v -> changeReplacement(oc, id, r -> r.withOriginal(v))));
				fields.add(textFieldRow("Show instead", rule.getReplacement(),
						v -> changeReplacement(oc, id, r -> r.withReplacement(v))));
				JButton remove = button("REMOVE REPLACEMENT");
				remove.addActionListener(e ->
				{
					changeReplacement(oc, id, r -> null);
					actions.rebuild();
				});
				fields.add(remove);
				content.add(accordionPanel(oc, "replacement:" + id, "REPLACEMENT", true, fields));
			}
			JButton add = button("+ ADD REPLACEMENT");
			add.addActionListener(e ->
			{
				java.util.List<com.improvedchat.overlay.OverlayTextReplacement> rules = new java.util.ArrayList<>(
						oc.getTextReplacements());
				rules.add(new com.improvedchat.overlay.OverlayTextReplacement());
				oc.setTextReplacements(rules);
				actions.save();
				actions.rebuild();
			});
			content.add(add);
			JTextField sample = new JTextField();
			styleField(sample);
			content.add(controlRow("Test message text", sample));
			JTextArea result = (JTextArea) components.help("");
			JButton test = button("TEST REPLACEMENTS");
			test.addActionListener(e -> result.setText("Overlay text: " + MessageColorRuleEngine
					.plainText(com.improvedchat.overlay.OverlayTextReplacements.displayText(oc, sample.getText()))));
			content.add(test);
			content.add(result);
		}
		return accordionPanel(oc, "replacements", "MESSAGE REPLACER (BETA)", false, content);
	}

	private void changeReplacement(OverlayConfig oc, String id,
			java.util.function.UnaryOperator<com.improvedchat.overlay.OverlayTextReplacement> change)
	{
		java.util.List<com.improvedchat.overlay.OverlayTextReplacement> rules = new java.util.ArrayList<>(
				oc.getTextReplacements());
		for (int i = 0; i < rules.size(); i++)
		{
			if (rules.get(i) == null || !id.equals(rules.get(i).getId()))
				continue;
			com.improvedchat.overlay.OverlayTextReplacement next = change.apply(rules.get(i));
			if (next == null)
				rules.remove(i);
			else
				rules.set(i, next);
			oc.setTextReplacements(rules);
			actions.save();
			return;
		}
	}

	private void updateNotification(OverlayConfig oc, java.util.function.UnaryOperator<Notification> change)
	{
		oc.setNotification(change.apply(oc.getNotification()));
		actions.save();
	}

	private Component messageSelectionHelp(OverlayConfig oc)
	{
		return oc.getMessageTypes().isEmpty() ? components.help("Choose message types to see live messages.")
				: Box.createVerticalStrut(0);
	}

	private Component growthDirection(OverlayConfig oc)
	{
		Component row = comboRow("Growth direction", new String[] { "Down", "Up" }, oc.isGrowUp() ? "Up" : "Down", v ->
		{
			oc.setGrowUp("Up".equals(v));
			actions.save();
		});
		enableTree(row, oc.isDynamicHeight());
		return row;
	}

	private Component inputPreviewOption(OverlayConfig oc)
	{
		Component row = checkRow("Preview only while typing", oc.isPreviewOnlyWhenTyping(), v ->
		{
			oc.setPreviewOnlyWhenTyping(v);
			actions.save();
		});
		enableTree(row, oc.isShowInputPreview());
		return row;
	}

	private JPanel buildFiltering(OverlayConfig oc)
	{
		JPanel filtering = panel(CARD);
		filtering.setLayout(new BoxLayout(filtering, BoxLayout.Y_AXIS));
		boolean overridden = plugin.isGlobalFilterOverride();
		Component globalToggle = checkRow("Use RuneLite Chat Filter", oc.isUseGlobalChatFilter(), v ->
		{
			oc.setUseGlobalChatFilter(v);
			actions.save();
			actions.rebuild();
		});
		enableTree(globalToggle, !overridden);
		filtering.add(globalToggle);
		boolean usesGlobal = overridden || oc.isUseGlobalChatFilter();
		if (usesGlobal)
		{
			filtering.add(components.help(overridden
					? "Global override is on. Change ‘Use Chat Filter Globally’ in Improved Chat and Overlays settings to use these custom rules."
					: "This overlay uses RuneLite's Chat Filter rules."));
			filtering.add(components.help(plugin.isGlobalFilterAvailable()
					? "RuneLite Chat Filter is enabled. Custom rules below are saved but inactive."
					: "RuneLite Chat Filter is disabled: no content filtering is applied. Enable it in RuneLite or turn off global filtering."));
		}
		JPanel custom = panel(CARD);
		custom.setLayout(new BoxLayout(custom, BoxLayout.Y_AXIS));
		custom.add(comboRow("Custom filter mode", OverlayFilterMode.values(), oc.getFilterMode(), v ->
		{
			oc.setFilterMode(v);
			actions.save();
			actions.rebuild();
		}));
		JPanel feedback = panel(CARD);
		feedback.setLayout(new BoxLayout(feedback, BoxLayout.Y_AXIS));
		Runnable validate = () ->
		{
			feedback.removeAll();
			if (oc.getFilterMode() != OverlayFilterMode.OFF)
			{
				for (String error : new OverlayMessageFilter().validationMessages(oc))
					feedback.add(components.help(error));
			}
			feedback.revalidate();
			feedback.repaint();
		};
		if (oc.getFilterMode() != OverlayFilterMode.OFF)
		{
			custom.add(textFieldRow("Words or phrases", oc.getFilteredWords(), v ->
			{
				oc.setFilteredWords(v);
				actions.save();
				validate.run();
			}));
			custom.add(textAreaRow("Regular expressions", oc.getFilteredRegex(), v ->
			{
				oc.setFilteredRegex(v);
				actions.save();
				validate.run();
			}));
			custom.add(textAreaRow("Player names", oc.getFilteredNames(), v ->
			{
				oc.setFilteredNames(v);
				actions.save();
				validate.run();
			}));
			custom.add(feedback);
			JTextField sampleName = new JTextField();
			JTextField sampleBody = new JTextField();
			styleField(sampleName);
			styleField(sampleBody);
			custom.add(controlRow("Test player name", sampleName));
			custom.add(controlRow("Test message", sampleBody));
			JButton test = button("TEST CUSTOM RULES");
			JTextArea result = (JTextArea) components.help("");
			test.addActionListener(e ->
			{
				boolean hidden = new OverlayMessageFilter().shouldExclude(oc, OverlayMessage.senderMessage(
						sampleName.getText(), null, sampleBody.getText(), 0, ChatMessageType.PUBLICCHAT, false));
				result.setText(hidden ? "Hidden by these custom rules." : "Allowed by these custom rules.");
				validate.run();
			});
			custom.add(test);
			custom.add(result);
		}
		validate.run();
		enableTree(custom, !usesGlobal);
		filtering.add(custom);
		return filtering;
	}

	private Component accordion(OverlayConfig oc, String key, String title, boolean defaultOpen, Component... rows)
	{
		JPanel content = panel(CARD);
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		for (Component row : rows)
			content.add(row);
		return accordionPanel(oc, key, title, defaultOpen, content);
	}

	private Component accordionPanel(OverlayConfig oc, String key, String title, boolean defaultOpen, JPanel content)
	{
		String stateKey = oc.getId() + ":" + key;
		boolean open = openSections.containsKey(stateKey) ? openSections.get(stateKey) : defaultOpen;

		JPanel root = panel(CARD);
		root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
		root.setBorder(BorderFactory.createLineBorder(BORDER));
		root.setAlignmentX(Component.LEFT_ALIGNMENT);
		root.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

		JButton header = button((open ? "▼  " : "▶  ") + title);
		header.setToolTipText(tooltipFor(title));
		header.setHorizontalAlignment(JButton.LEFT);
		header.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
		header.setForeground(ACCENT);
		header.setBackground(CARD_ALT);
		header.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
		header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
		root.add(header);

		alignStackChildren(content);
		content.setBorder(BorderFactory.createEmptyBorder(3, 7, 6, 7));
		content.setAlignmentX(Component.LEFT_ALIGNMENT);
		content.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
		content.setVisible(open);
		root.add(content);

		header.addActionListener(e ->
		{
			boolean next = !content.isVisible();
			content.setVisible(next);
			openSections.put(stateKey, next);
			header.setText((next ? "▼  " : "▶  ") + title);

			for (java.awt.Container ancestor = root; ancestor != null; ancestor = ancestor.getParent())
			{
				ancestor.invalidate();
				if (ancestor == components.owner)
					break;
			}
			root.revalidate();
			root.repaint();
		});
		return root;
	}

	private boolean hasClanMessages(OverlayConfig oc)
	{
		return oc.getMessageTypes().contains(ChatMessageType.CLAN_CHAT)
				|| oc.getMessageTypes().contains(ChatMessageType.CLAN_GUEST_CHAT)
				|| oc.getMessageTypes().contains(ChatMessageType.CLAN_GIM_CHAT);
	}

	private Component overlayHotkeyRow(OverlayConfig oc)
	{
		JButton key = button(oc.getToggleKeybind().toString());
		key.setFocusTraversalKeysEnabled(false);
		key.setToolTipText(
				"Click, then press a key combination. Escape clears it. Overlays sharing a key toggle together; Show overlay still controls chatbox visibility.");
		key.addActionListener(e ->
		{
			key.setText("Press a key");
			key.requestFocusInWindow();
		});
		key.addKeyListener(new java.awt.event.KeyAdapter()
		{
			@Override
			public void keyPressed(java.awt.event.KeyEvent e)
			{
				e.consume();
				int code = e.getKeyCode();
				if (code == java.awt.event.KeyEvent.VK_SHIFT || code == java.awt.event.KeyEvent.VK_CONTROL
						|| code == java.awt.event.KeyEvent.VK_ALT || code == java.awt.event.KeyEvent.VK_META)
					return;
				oc.setToggleKeybind(
						code == java.awt.event.KeyEvent.VK_ESCAPE ? net.runelite.client.config.Keybind.NOT_SET
								: new net.runelite.client.config.Keybind(e));
				key.setText(oc.getToggleKeybind().toString());
				actions.save();
			}

			@Override
			public void keyReleased(java.awt.event.KeyEvent e)
			{
				e.consume();
			}

			@Override
			public void keyTyped(java.awt.event.KeyEvent e)
			{
				e.consume();
			}
		});
		key.addFocusListener(new FocusAdapter()
		{
			@Override
			public void focusLost(FocusEvent e)
			{
				key.setText(oc.getToggleKeybind().toString());
			}
		});
		return controlRow("Toggle hotkey", key);
	}

	private Component messageTypesRow(OverlayConfig oc)
	{
		JButton b = button(oc.getMessageTypes().size() + " selected");
		b.setPreferredSize(new Dimension(102, 24));
		b.setMaximumSize(new Dimension(102, 24));
		b.addActionListener(e -> showMessageTypeMenu(oc, b));
		return controlRow("Message Types", b);
	}

	private void showMessageTypeMenu(OverlayConfig oc, JButton anchor)
	{
		JPopupMenu menu = new JPopupMenu();
		JMenuItem all = new JMenuItem("Select All");
		all.addActionListener(e ->
		{
			EnumSet<ChatMessageType> set = EnumSet.noneOf(ChatMessageType.class);
			for (MessageCategory cat : MessageCategory.values())
				set.addAll(cat.getTypes());
			oc.setMessageTypes(set);
			actions.save();
			actions.rebuild();
		});
		JMenuItem clear = new JMenuItem("Clear All");
		clear.addActionListener(e ->
		{
			oc.setMessageTypes(EnumSet.noneOf(ChatMessageType.class));
			actions.save();
			actions.rebuild();
		});
		menu.add(all);
		menu.add(clear);
		menu.addSeparator();

		for (MessageCategory cat : MessageCategory.values())
		{
			Set<ChatMessageType> selectedNow = oc.getMessageTypes();
			boolean allSelected = !cat.getTypes().isEmpty() && selectedNow.containsAll(cat.getTypes());
			boolean anySelected = false;
			for (ChatMessageType type : cat.getTypes())
			{
				if (selectedNow.contains(type))
				{
					anySelected = true;
					break;
				}
			}

			String prefix = allSelected ? "✓ " : (anySelected ? "• " : "");
			JMenu sub = new JMenu(prefix + cat.toString());
			JCheckBoxMenuItem wholeCategory = new JCheckBoxMenuItem("Entire " + cat.toString(), allSelected);
			wholeCategory.setToolTipText("Select or clear every message type in this category.");
			wholeCategory.addActionListener(e ->
			{
				Set<ChatMessageType> current = oc.getMessageTypes();
				EnumSet<ChatMessageType> copy = current.isEmpty() ? EnumSet.noneOf(ChatMessageType.class)
						: EnumSet.copyOf(current);
				if (wholeCategory.isSelected())
					copy.addAll(cat.getTypes());
				else
					copy.removeAll(cat.getTypes());
				oc.setMessageTypes(copy);
				actions.save();
				actions.rebuild();
			});
			sub.add(wholeCategory);
			sub.addSeparator();

			for (ChatMessageType type : cat.getTypes())
			{
				JCheckBoxMenuItem item = new JCheckBoxMenuItem(pretty(type.name()),
						oc.getMessageTypes().contains(type));
				item.setToolTipText("Include " + pretty(type.name()) + " messages in this overlay.");
				item.addActionListener(e ->
				{
					Set<ChatMessageType> current = oc.getMessageTypes();
					EnumSet<ChatMessageType> copy = current.isEmpty() ? EnumSet.noneOf(ChatMessageType.class)
							: EnumSet.copyOf(current);
					if (item.isSelected())
						copy.add(type);
					else
						copy.remove(type);
					oc.setMessageTypes(copy);
					actions.save();
					actions.rebuild();
				});
				sub.add(item);
			}
			menu.add(sub);
		}
		menu.show(anchor, 0, anchor.getHeight());
	}
}
