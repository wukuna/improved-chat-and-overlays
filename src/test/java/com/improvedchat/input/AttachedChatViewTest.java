package com.improvedchat.input;

import com.improvedchat.ImprovedChatPlugin;
import com.improvedchat.chatbox.offline.ClanChatPresentationService;
import com.improvedchat.model.OverlayMessage;
import com.improvedchat.overlay.DynamicChatOverlay;
import com.improvedchat.overlay.OverlayConfig;
import com.improvedchat.overlay.OverlayFilterMode;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.EnumSet;
import java.util.List;
import net.runelite.api.ChatMessageType;
import net.runelite.api.MenuAction;
import net.runelite.api.Player;
import net.runelite.api.clan.ClanID;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.VarClientID;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.events.OverlayMenuClicked;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class AttachedChatViewTest
{
	private final ChatInputDockTest.Fixture f = new ChatInputDockTest.Fixture();
	private final ImprovedChatPlugin plugin = new ImprovedChatPlugin();
	private final OverlayConfig host = OverlayConfig.createDefault("Clan", EnumSet.of(ChatMessageType.CLAN_CHAT), true);
	private DynamicChatOverlay overlay;

	@Before
	public void attach() throws Exception
	{
		set("client", f.client);
		set("config", f.settings);
		set("inputDock", f.dock);
		set("pluginManager", mock(PluginManager.class));
		set("runeLiteConfig", new RuneLiteConfig() {});
		set("nativeChatActive", true);
		Player self = mock(Player.class);
		when(self.getName()).thenReturn("Me");
		when(f.client.getLocalPlayer()).thenReturn(self);
		host.setShow(true);
		host.setShowInputPreview(false);
		host.setFadeOutDuration(0);
		host.setShowTimestamp(false);
		host.setWidgetWidth(440);
		f.settings.placement = InputDockPlacement.BOTTOM;
		f.settings.target = host.getId();
		f.settings.follow = true;
		f.settings.counts = true;
		plugin.getOverlayConfigs().add(host);
		ClanChatPresentationService clan = new ClanChatPresentationService();
		Field client = ClanChatPresentationService.class.getDeclaredField("client");
		client.setAccessible(true);
		client.set(clan, f.client);
		overlay = new DynamicChatOverlay(plugin, f.settings, f.client, null, clan, host);
	}

	private void set(String name, Object value) throws Exception
	{
		Field field = ImprovedChatPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(plugin, value);
	}

	private void receive(ChatMessageType type, String body)
	{
		plugin.onChatMessage(new ChatMessage(null, type, "Alice", body, "Room", 0));
	}

	private List<OverlayMessage> visible()
	{
		return plugin.selectMessages(host, host.isScrollHistory(), f.dock.followedMode(host.getId()));
	}

	private void select(ChatInputMode mode)
	{
		when(f.client.getVarcIntValue(VarClientID.CHATBOX_MODE)).thenReturn(mode.value);
	}

	@Test
	public void viewsSwitchWithoutChangingTheHostOrOtherOverlays()
	{
		OverlayConfig other = OverlayConfig.createDefault("Other", EnumSet.of(ChatMessageType.CLAN_CHAT), true);
		receive(ChatMessageType.CLAN_CHAT, "clan");
		receive(ChatMessageType.PUBLICCHAT, "public");
		receive(ChatMessageType.MODCHAT, "mod");
		receive(ChatMessageType.FRIENDSCHAT, "friends");
		receive(ChatMessageType.CLAN_GIM_CHAT, "group");
		receive(ChatMessageType.CLAN_GUEST_CHAT, "guest");
		for (boolean history : new boolean[] { false, true })
		{
			host.setScrollHistory(history);
			select(ChatInputMode.PUBLIC);
			assertEquals(2, visible().size());
			assertEquals("public", visible().get(0).getMessage());
			assertEquals("mod", visible().get(1).getMessage());
			assertNull(f.dock.followedMode(other.getId()));
			assertEquals("clan", plugin.getMessagesForOverlay(other).get(0).getMessage());
			select(ChatInputMode.CLAN);
			assertEquals("clan", visible().get(0).getMessage());
			select(ChatInputMode.CHANNEL);
			assertEquals("friends", visible().get(0).getMessage());
			select(ChatInputMode.GIM);
			assertEquals("group", visible().get(0).getMessage());
			select(ChatInputMode.PUBLIC);
			assertEquals(2, visible().size());
		}
		f.settings.follow = false;
		assertEquals("clan", visible().get(0).getMessage());
		assertEquals(EnumSet.of(ChatMessageType.CLAN_CHAT), host.getMessageTypes());
		verify(f.client, never()).setVarcIntValue(anyInt(), anyInt());
	}

	@Test
	public void unsupportedDisabledAndFloatingModesKeepOriginalMessages()
	{
		receive(ChatMessageType.CLAN_CHAT, "saved");
		select(ChatInputMode.GIM);
		when(f.client.getClanChannel(ClanID.GROUP_IRONMAN)).thenReturn(null);
		assertNull(f.dock.followedMode(host.getId()));
		select(ChatInputMode.PUBLIC);
		f.settings.publicButton = false;
		assertNull(f.dock.followedMode(host.getId()));
		f.settings.publicButton = true;
		assertEquals(1, f.dock.unreadCount(ChatInputMode.CLAN));
		f.settings.placement = InputDockPlacement.FLOATING;
		net.runelite.client.events.ConfigChanged event = new net.runelite.client.events.ConfigChanged();
		event.setGroup("improvedchat");
		event.setKey("inputDockPlacement");
		f.dock.onConfigChanged(event);
		assertEquals("saved", visible().get(0).getMessage());
		assertEquals(0, f.dock.unreadCount(ChatInputMode.CLAN));
	}

	@Test
	public void badgesFollowFiltersAndAcknowledgeOnlyTheChosenChannel() throws Exception
	{
		host.setFilterMode(OverlayFilterMode.HIDE_MATCHES);
		host.setFilteredWords("blocked");
		select(ChatInputMode.PUBLIC);
		receive(ChatMessageType.CLAN_CHAT, "blocked");
		plugin.onChatMessage(new ChatMessage(null, ChatMessageType.CLAN_CHAT, "Me", "mine", "Room", 0));
		receive(ChatMessageType.PUBLICCHAT, "active");
		receive(ChatMessageType.CLAN_GUEST_CHAT, "guest");
		assertEquals(0, f.dock.unreadCount(ChatInputMode.PUBLIC));
		assertEquals(0, f.dock.unreadCount(ChatInputMode.CLAN));
		receive(ChatMessageType.CLAN_CHAT, "one");
		receive(ChatMessageType.CLAN_CHAT, "two");
		receive(ChatMessageType.FRIENDSCHAT, "friends");
		assertEquals(2, f.dock.unreadCount(ChatInputMode.CLAN));
		assertEquals(1, f.dock.unreadCount(ChatInputMode.CHANNEL));
		f.paint(false);
		assertTrue(f.press(ChatInputMode.CLAN, 0).isConsumed());
		f.runQueued();
		verify(f.client).setVarcIntValue(VarClientID.CHATBOX_MODE, ChatInputMode.CLAN.value);
		verify(f.client, never()).setVarcIntValue(eq(VarClientID.CHAT_VIEW), anyInt());
		assertEquals(0, f.dock.unreadCount(ChatInputMode.CLAN));
		assertEquals(1, f.dock.unreadCount(ChatInputMode.CHANNEL));
		f.dock.onProfileChanged(new ProfileChanged());
		assertEquals(0, f.dock.unreadCount(ChatInputMode.CHANNEL));
		f.settings.counts = false;
		receive(ChatMessageType.CLAN_CHAT, "disabled");
		assertEquals(0, f.dock.unreadCount(ChatInputMode.CLAN));
	}

	@Test
	public void disablingFollowRestoresTheOriginalChannelsAndDropsPendingCounts()
	{
		select(ChatInputMode.PUBLIC);
		receive(ChatMessageType.CLAN_CHAT, "first");
		assertEquals(1, f.dock.unreadCount(ChatInputMode.CLAN));
		f.settings.follow = false;
		net.runelite.client.events.ConfigChanged event = new net.runelite.client.events.ConfigChanged();
		event.setGroup("improvedchat");
		event.setKey("inputDockFollow");
		f.dock.onConfigChanged(event);
		receive(ChatMessageType.CLAN_CHAT, "second");
		assertEquals(2, visible().size());
		assertEquals(0, f.dock.unreadCount(ChatInputMode.CLAN));
	}

	@Test
	public void clearIsLocalToTheDisplayedChannel()
	{
		select(ChatInputMode.PUBLIC);
		receive(ChatMessageType.CLAN_CHAT, "retained");
		receive(ChatMessageType.PUBLICCHAT, "old");
		plugin.onOverlayMenuClicked(new OverlayMenuClicked(
				new OverlayMenuEntry(MenuAction.RUNELITE_OVERLAY, "Clear", "Clan history"), overlay));
		assertTrue(visible().isEmpty());
		select(ChatInputMode.CLAN);
		assertEquals("retained", visible().get(0).getMessage());
		receive(ChatMessageType.PUBLICCHAT, "new");
		select(ChatInputMode.PUBLIC);
		assertEquals(1, visible().size());
		assertEquals("new", visible().get(0).getMessage());
	}

	@Test
	public void badgesStayInsideTheSameButtonAtEveryPlacementAndScale()
	{
		select(ChatInputMode.PUBLIC);
		for (InputDockPlacement placement : new InputDockPlacement[] {
				InputDockPlacement.BOTTOM, InputDockPlacement.LEFT, InputDockPlacement.RIGHT })
		{
			f.settings.placement = placement;
			for (int scale : new int[] { 60, 100, 200 })
			{
				f.settings.scale = scale;
				f.dock.clearUnread();
				f.paint(false);
				Dimension size = f.layout.size;
				for (int i = 0; i < 120; i++)
					f.dock.recordUnread(ChatInputMode.CLAN);
				f.paint(false);
				assertEquals(100, f.dock.unreadCount(ChatInputMode.CLAN));
				assertEquals(size, f.layout.size);
				select(ChatInputMode.CLAN);
				f.paint(false);
				assertEquals(0, f.dock.unreadCount(ChatInputMode.CLAN));
				select(ChatInputMode.PUBLIC);
			}
		}
	}

	@Test
	public void realAttachedRenderingFollowsChannelChanges() throws Exception
	{
		receive(ChatMessageType.PUBLICCHAT, "public");
		receive(ChatMessageType.CLAN_CHAT, "clan");
		host.setScrollHistory(true);
		host.setDynamicHeight(true);
		host.setGrowUp(false);
		select(ChatInputMode.PUBLIC);
		BufferedImage first = render();
		select(ChatInputMode.CLAN);
		BufferedImage second = render();
		select(ChatInputMode.PUBLIC);
		for (int i = 0; i < 3; i++)
			receive(ChatMessageType.CLAN_CHAT, "hello " + i);
		receive(ChatMessageType.FRIENDSCHAT, "one");
		receive(ChatMessageType.CLAN_GIM_CHAT, "two");
		javax.imageio.ImageIO.write(render(), "png", new java.io.File("build/dock-unread.png"));
		select(ChatInputMode.CLAN);
		render();
		assertEquals(0, f.dock.unreadCount(ChatInputMode.CLAN));
		assertFalse(java.util.Arrays.equals(first.getRGB(0, 0, 440, 24, null, 0, 440),
				second.getRGB(0, 0, 440, 24, null, 0, 440)));
	}

	private BufferedImage render()
	{
		BufferedImage image = new BufferedImage(650, 350, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setClip(0, 0, 650, 350);
		assertNotNull(overlay.render(g));
		g.dispose();
		return image;
	}
}
