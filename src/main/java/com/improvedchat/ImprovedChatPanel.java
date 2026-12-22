package com.improvedchat;

import com.improvedchat.overlay.OverlayConfig;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.HashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import net.runelite.client.ui.PluginPanel;
import static com.improvedchat.ChatPanelComponents.*;

public class ImprovedChatPanel extends PluginPanel
{
	private final ImprovedChatPlugin plugin;
	private final ChatPanelComponents components = new ChatPanelComponents(this);
	private final OverlayEditor editor;
	private final Map<String, JButton> overlaySelectors = new HashMap<>();
	private String editingOverlayId;
	private String selectedOverlayId;
	private javax.swing.JComboBox<DockTarget> selectedOverlay;
	private String renderedOverlayId;
	private JScrollPane pageScroll;
	private JScrollPane editorScroll;
	private final JPanel editorPage = new JPanel(new BorderLayout());
	private final OverlayEditorWindow editorWindow;
	private int sidebarTab;
	private volatile boolean closed;
	private int rebuildVersion;

	public ImprovedChatPanel(ImprovedChatPlugin plugin)
	{
		this(plugin, new OverlayEditorWindow());
	}

	ImprovedChatPanel(ImprovedChatPlugin plugin, OverlayEditorWindow editorWindow)
	{
		super(false);
		this.plugin = plugin;
		this.editorWindow = editorWindow;
		this.editor = new OverlayEditor(plugin, components, editorPage, new OverlayEditor.Actions()
		{
			public void save()
			{
				saveOverlay();
			}

			public void rebuild()
			{
				ImprovedChatPanel.this.rebuild();
			}

			public void open(String id)
			{
				openEditor(id);
			}

			public void delete(OverlayConfig overlay)
			{
				plugin.removeOverlay(overlay);
				editingOverlayId = null;
				ImprovedChatPanel.this.rebuild();
			}
		});
		setLayout(new BorderLayout());
		setBackground(BG);
		rebuild();
	}

	public final void rebuild()
	{
		if (!SwingUtilities.isEventDispatchThread())
		{
			SwingUtilities.invokeLater(this::rebuild);
			return;
		}
		if (closed)
			return;
		int listPosition = pageScroll == null ? 0 : pageScroll.getVerticalScrollBar().getValue();
		boolean sameEditor = java.util.Objects.equals(renderedOverlayId, editingOverlayId);
		int editorPosition = sameEditor && editorScroll != null ? editorScroll.getVerticalScrollBar().getValue() : 0;
		int version = ++rebuildVersion;
		if (editingOverlayId != null && findOverlay(editingOverlayId) == null)
			closeEditor();
		overlaySelectors.clear();
		removeAll();
		add(buildHeader(), BorderLayout.NORTH);
		JTabbedPane navigation = new JTabbedPane();
		navigation.setName("sidebar-tabs");
		navigation.addTab("Overlays", buildOverlaysPage());
		navigation.addTab("Input", buildInputPage());
		navigation.addTab("Chatbox", buildChatboxPage());
		navigation.addTab("General", buildToolsPage());
		SidebarStyle.tabs(navigation);
		navigation.setSelectedIndex(sidebarTab);
		navigation.addChangeListener(e -> sidebarTab = navigation.getSelectedIndex());
		add(navigation, BorderLayout.CENTER);
		OverlayConfig selected = findOverlay(editingOverlayId);
		if (selected == null)
		{
			closeEditor();
		}
		else
		{
			editorPage.removeAll();
			editorScroll = scroll(editor.build(selected));
			editorPage.add(editorScroll, BorderLayout.CENTER);
			editorWindow.title("Edit overlay — " + selected.getName());
			editorPage.revalidate();
			editorPage.repaint();
		}
		renderedOverlayId = editingOverlayId;
		revalidate();
		repaint();
		SwingUtilities.invokeLater(() ->
		{
			if (closed || version != rebuildVersion)
				return;
			if (pageScroll != null)
				pageScroll.getVerticalScrollBar().setValue(listPosition);
			if (editorScroll != null)
				editorScroll.getVerticalScrollBar().setValue(editorPosition);
		});
	}

	private void openEditor(String id)
	{
		if (closed || findOverlay(id) == null)
			return;
		editingOverlayId = id;
		selectedOverlayId = id;
		rebuild();
		editorWindow.open(this, editorPage, "Edit overlay — " + findOverlay(id).getName(), () ->
		{
			closeEditor();
			rebuild();
		});
	}

	private void closeEditor()
	{
		editorWindow.close();
		editingOverlayId = null;
		renderedOverlayId = null;
		editorScroll = null;
		editorPage.removeAll();
	}

	public void close()
	{
		closed = true;
		if (SwingUtilities.isEventDispatchThread())
			closeEditor();
		else
			SwingUtilities.invokeLater(this::closeEditor);
	}

	private Component buildToolsPage()
	{
		WidthTrackingPanel body = verticalPage();
		JButton settings = button("Native chatbox settings…");
		settings.setToolTipText("Native chatbox, border, cleanup and dialogue settings.");
		settings.addActionListener(e -> plugin.openSettings());
		body.add(settings);
		body.add(Box.createVerticalStrut(8));
		JButton controls = button("Overlay controls…");
		controls.setAlignmentX(Component.LEFT_ALIGNMENT);
		Component help = components.help("Select an overlay in the Overlays tab to edit it. Pop-out editors show the same settings in a separate window. "
				+ "Hold Alt and drag an overlay to move it; right-click it for more actions.");
		help.setVisible(false);
		controls.addActionListener(e ->
		{
			help.setVisible(!help.isVisible());
			body.revalidate();
		});
		body.add(controls);
		body.add(help);
		body.add(Box.createVerticalGlue());
		return scroll(body);
	}

	private void addInputDockControls(JPanel body)
	{
		ImprovedChatConfig config = plugin.getInputDockConfig();
		if (config == null)
			return;
		
		body.add(checkRow("Show input dock", config.inputDockEnabled(),
				value -> plugin.setInputDockSetting("inputDockEnabled", value)));
		if (config.inputDockEnabled())
		{
			body.add(checkRow("Public", config.inputDockPublic(),
					value -> plugin.setInputDockSetting("inputDockPublic", value)));
			body.add(checkRow("Clan", config.inputDockClan(),
					value -> plugin.setInputDockSetting("inputDockClan", value)));
			body.add(checkRow("Channel", config.inputDockChannel(),
					value -> plugin.setInputDockSetting("inputDockChannel", value)));
			body.add(checkRow("GIM (when available)", config.inputDockGim(),
					value -> plugin.setInputDockSetting("inputDockGim", value)));
			body.add(spinnerRow("Button size (%)", Math.max(60, Math.min(200, config.inputDockScale())), 60, 200, 5,
					value -> plugin.setInputDockSetting("inputDockScale", value)));
			body.add(comboRow("Placement", com.improvedchat.input.InputDockPlacement.values(),
					config.inputDockPlacement(), value -> plugin.setInputDockSetting("inputDockPlacement", value)));
			if (config.inputDockPlacement() != com.improvedchat.input.InputDockPlacement.FLOATING)
			{
				java.util.List<DockTarget> targets = new java.util.ArrayList<>();
				DockTarget selected = new DockTarget("", "Choose overlay…");
				targets.add(selected);
				for (OverlayConfig overlay : plugin.getOverlayConfigs())
				{
					DockTarget target = new DockTarget(overlay.getId(), overlay.getName());
					targets.add(target);
					if (overlay.getId().equals(config.inputDockTarget()))
						selected = target;
				}
				body.add(comboRow("Attach to", targets.toArray(new DockTarget[0]), selected,
						value -> plugin.setInputDockSetting("inputDockTarget", value.id)));
				if (!selected.id.isEmpty())
				{
					body.add(checkRow("Show selected chat", config.inputDockFollow(),
							value -> plugin.setInputDockSetting("inputDockFollow", value)));
					if (config.inputDockFollow())
						body.add(checkRow("Show unread counts", config.inputDockUnread(),
								value -> plugin.setInputDockSetting("inputDockUnread", value)));
				}
			}
			dockHelp(body);
		}
		body.add(Box.createVerticalStrut(12));
	}

	private void dockHelp(JPanel body)
	{
		JPanel more = SidebarStyle.section(body, "More settings", false);
		more.add(components.help("Dock buttons always switch where you type. Alt-drag a floating dock to move or resize it."));
		more.setToolTipText("Channel means Friends Chat. Unavailable chats are dimmed. Attached docks follow their overlay's visibility and frame.");
	}

	private static final class DockTarget
	{
		final String id;
		String name;

		DockTarget(String id, String name)
		{
			this.id = id;
			this.name = name;
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	private Component buildHeader()
	{
		JPanel root = panel(BG);
		root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
		root.setBorder(BorderFactory.createEmptyBorder(9, 7, 7, 7));

		JPanel heading = panel(BG);
		heading.setAlignmentX(Component.LEFT_ALIGNMENT);
		heading.setLayout(new BorderLayout(4, 0));
		heading.add(SidebarStyle.title("IMPROVED CHAT"), BorderLayout.CENTER);
		root.add(heading);
		String warning = plugin.getConfigRecoveryMessage();
		if (warning != null)
		{
			JButton notice = button("Settings notice…");
			notice.setAlignmentX(Component.LEFT_ALIGNMENT);
			notice.setForeground(new Color(245, 190, 90));
			notice.setToolTipText(warning);
			notice.addActionListener(e ->
			{
				JTextArea text = new JTextArea(warning, 0, 40);
				text.setLineWrap(true);
				text.setWrapStyleWord(true);
				text.setEditable(false);
				text.setOpaque(false);
				JOptionPane.showMessageDialog(this, text, "Settings notice", JOptionPane.WARNING_MESSAGE);
			});
			root.add(Box.createVerticalStrut(5));
			root.add(notice);
		}
		return root;
	}

	private Component buildOverlaysPage()
	{
		WidthTrackingPanel body = verticalPage();
		JPanel toolbar = panel(BG);
		toolbar.setLayout(new BorderLayout(4, 0));
		javax.swing.JComboBox<DockTarget> selector = new javax.swing.JComboBox<>();
		selector.setName("selected-overlay");
		selectedOverlay = selector;
		for (OverlayConfig overlay : plugin.getOverlayConfigs())
			selector.addItem(new DockTarget(overlay.getId(), overlay.getName()));
		if (findOverlay(selectedOverlayId) == null && selector.getItemCount() > 0)
			selectedOverlayId = selector.getItemAt(0).id;
		for (int i = 0; i < selector.getItemCount(); i++)
			if (selector.getItemAt(i).id.equals(selectedOverlayId))
				selector.setSelectedIndex(i);
		SidebarStyle.control(selector);
		selector.addActionListener(event ->
		{
			DockTarget selected = (DockTarget) selector.getSelectedItem();
			selectedOverlayId = selected == null ? null : selected.id;
			if (editingOverlayId != null)
				editingOverlayId = selectedOverlayId;
			rebuild();
		});
		toolbar.add(selector, BorderLayout.CENTER);
		JButton add = button("+ New");
		add.addActionListener(e -> showCreateOverlayMenu(add));
		toolbar.add(add, BorderLayout.EAST);
		toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		body.add(toolbar);
		body.add(Box.createVerticalStrut(6));
		OverlayConfig selected = findOverlay(selectedOverlayId);
		if (selected != null && editingOverlayId == null)
			body.add(editor.build(selected));
		else if (selected == null)
			body.add(components.help("Create an overlay to get started."));
		JPanel manage = SidebarStyle.column();
		for (OverlayConfig overlay : plugin.getOverlayConfigs())
		{
			manage.add(overlayCard(overlay));
			manage.add(Box.createVerticalStrut(6));
		}
		SidebarStyle.section(body, "Pop-out editors", manage, false);
		pageScroll = scroll(body);
		return pageScroll;
	}

	private Component buildInputPage()
	{
		JPanel body = SidebarStyle.column();
		JPanel dock = SidebarStyle.section(body, "Chat input dock", true);
		addInputDockControls(dock);
		return SidebarStyle.scroll(body);
	}

	private Component buildChatboxPage()
	{
		JPanel body = SidebarStyle.column();
		ImprovedChatConfig config = plugin.getInputDockConfig();
		if (config != null)
		{
			JPanel display = SidebarStyle.section(body, "Native chatbox", true);
			display.add(checkRow("Collapsible chat", config.enableCollapsibleChat(),
					value -> plugin.setInputDockSetting("enableCollapsibleChat", value)));
			display.add(checkRow("Hide default private chat", config.hidePrivateChat(),
					value -> plugin.setInputDockSetting("hidePrivateChat", value)));
		}
		JButton settings = button("More chatbox settings…");
		settings.setToolTipText("Chat visibility, hotkeys, resizing, borders and dialogue settings.");
		settings.addActionListener(event -> plugin.openSettings());
		body.add(settings);
		return SidebarStyle.scroll(body);
	}

	private Component overlayCard(OverlayConfig oc)
	{
		JPanel card = panel(CARD);
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(oc.getId().equals(editingOverlayId) ? ACCENT : BORDER),
				BorderFactory.createEmptyBorder(2, 3, 2, 3)));
		card.setAlignmentX(Component.LEFT_ALIGNMENT);
		JPanel top = panel(CARD);
		top.setLayout(new BorderLayout(4, 0));
		JButton edit = button("");
		PlainText.set(edit, oc.getName() + "  ↗");
		edit.setName("overlay-selector");
		edit.setHorizontalAlignment(JButton.LEFT);
		edit.setToolTipText("Open the same settings for " + oc.getName() + " in a separate window");
		edit.addActionListener(e -> openEditor(oc.getId()));
		overlaySelectors.put(oc.getId(), edit);
		top.add(edit, BorderLayout.CENTER);
		JCheckBox enabled = new JCheckBox("", oc.isShow());
		enabled.setToolTipText("Enable " + oc.getName());
		enabled.getAccessibleContext().setAccessibleName("Enable " + oc.getName());
		enabled.setOpaque(false);
		enabled.addActionListener(e ->
		{
			oc.setShow(enabled.isSelected());
			saveOverlay();
			rebuild();
		});
		top.add(enabled, BorderLayout.EAST);
		card.add(top);
		edit.setToolTipText("Open the same overlay settings in a separate window. " + messageSummary(oc) + " · " + fadeLabel(oc));
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
		return card;
	}

	private void showCreateOverlayMenu(JButton anchor)
	{
		JPopupMenu menu = new JPopupMenu();
		addTemplate(menu, "Game Alerts", "game");
		addTemplate(menu, "Private Messages", "private");
		addTemplate(menu, "Clan Chat", "clan");
		addTemplate(menu, "All Messages", "all");
		menu.addSeparator();
		addTemplate(menu, "Custom Overlay", "custom");
		menu.show(anchor, 0, anchor.getHeight());
	}

	private void addTemplate(JPopupMenu menu, String name, String template)
	{
		JMenuItem item = new JMenuItem(name);
		item.addActionListener(e -> createOverlay(name, template));
		menu.add(item);
	}

	private void createOverlay(String name, String template)
	{
		OverlayConfig oc = OverlayConfig.preset(name, template);
		oc.getTextSettings();
		plugin.addConfiguredOverlay(oc);
		sidebarTab = 0;
		openEditor(oc.getId());
	}

	private void saveOverlay()
	{
		if (closed)
			return;
		plugin.onOverlayConfigChanged();
		if (selectedOverlay != null)
		{
			for (int i = 0; i < selectedOverlay.getItemCount(); i++)
			{
				DockTarget target = selectedOverlay.getItemAt(i);
				OverlayConfig overlay = findOverlay(target.id);
				if (overlay != null)
					target.name = overlay.getName();
			}
			selectedOverlay.repaint();
		}
		OverlayConfig current = findOverlay(editingOverlayId);
		if (current != null)
			editorWindow.title("Edit overlay — " + current.getName());
		for (OverlayConfig oc : plugin.getOverlayConfigs())
		{
			JButton selector = overlaySelectors.get(oc.getId());
			if (selector != null)
			{
				selector.setText(oc.getName() + "  ↗");
				selector.setToolTipText("Open the same settings for " + oc.getName() + " in a separate window");
			}
		}
	}

	private OverlayConfig findOverlay(String id)
	{
		for (OverlayConfig oc : plugin.getOverlayConfigs())
		{
			if (oc.getId().equals(id))
				return oc;
		}
		return null;
	}

	private String messageSummary(OverlayConfig oc)
	{
		int count = oc.getMessageTypes().size();
		if (count == 0)
			return "No types";
		if (count == 1)
			return "1 type";
		return count + " types";
	}

	private String fadeLabel(OverlayConfig oc)
	{
		return oc.getFadeOutDuration() == 0 ? "No fade" : oc.getFadeOutDuration() + "s fade";
	}

}
