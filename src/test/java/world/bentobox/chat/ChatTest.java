package world.bentobox.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import world.bentobox.bentobox.api.addons.AddonDescription;
import world.bentobox.bentobox.api.addons.GameModeAddon;
import world.bentobox.bentobox.api.placeholders.PlaceholderReplacer;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.managers.PlaceholdersManager;
import world.bentobox.chat.listeners.ChatListener;

class ChatTest extends CommonTestSetup {

    private Chat chat;
    private GameModeAddon bskyblock;
    private World bskyblockOverWorld;

    @BeforeEach
    @Override
    public void setUp() throws Exception {
        super.setUp();
        chat = WhiteBox.newUninitializedInstance(Chat.class);
        WhiteBox.setInternalState(chat, "settings", settings);

        bskyblockOverWorld = mock(World.class);
        bskyblock = mock(GameModeAddon.class);
        AddonDescription desc = new AddonDescription.Builder("world.bentobox.bskyblock.BSkyBlock", "BSkyBlock", "1.0.0").build();
        when(bskyblock.getDescription()).thenReturn(desc);
        when(bskyblock.getOverWorld()).thenReturn(bskyblockOverWorld);
        when(am.getGameModeAddons()).thenReturn(List.of(bskyblock));
    }

    @Test
    void getWorldsFromExtra_emptyConfig_returnsEmpty() {
        when(settings.getExtraChatWorlds()).thenReturn(Map.of());

        List<World> result = chat.getWorldsFromExtra("any_world");

        assertTrue(result.isEmpty());
    }

    @Test
    void getWorldsFromExtra_exactMatch_returnsOverworld() {
        when(settings.getExtraChatWorlds()).thenReturn(Map.of("BSkyBlock", List.of("spawn_world")));

        List<World> result = chat.getWorldsFromExtra("spawn_world");

        assertEquals(List.of(bskyblockOverWorld), result);
    }

    @Test
    void getWorldsFromExtra_caseInsensitiveWorldName_returnsOverworld() {
        // Config lists "Spawn_World" but server names it "spawn_world"
        when(settings.getExtraChatWorlds()).thenReturn(Map.of("BSkyBlock", List.of("Spawn_World")));

        List<World> result = chat.getWorldsFromExtra("spawn_world");

        assertEquals(List.of(bskyblockOverWorld), result);
    }

    @Test
    void getWorldsFromExtra_noMatchingWorld_returnsEmpty() {
        when(settings.getExtraChatWorlds()).thenReturn(Map.of("BSkyBlock", List.of("spawn_world")));

        List<World> result = chat.getWorldsFromExtra("some_other_world");

        assertTrue(result.isEmpty());
    }

    @Test
    void getWorldsFromExtra_unknownGameMode_returnsEmpty() {
        // Config references a game mode that isn't registered
        when(settings.getExtraChatWorlds()).thenReturn(Map.of("UnknownMode", List.of("spawn_world")));

        List<World> result = chat.getWorldsFromExtra("spawn_world");

        assertTrue(result.isEmpty());
    }

    @Test
    void getWorldsFromExtra_multipleGameModes_returnsAllMatchingOverworlds() {
        GameModeAddon acidisland = mock(GameModeAddon.class);
        World acidOverWorld = mock(World.class);
        AddonDescription acidDesc = new AddonDescription.Builder("world.bentobox.acidisland.AcidIsland", "AcidIsland", "1.0.0").build();
        when(acidisland.getDescription()).thenReturn(acidDesc);
        when(acidisland.getOverWorld()).thenReturn(acidOverWorld);
        when(am.getGameModeAddons()).thenReturn(List.of(bskyblock, acidisland));

        when(settings.getExtraChatWorlds()).thenReturn(Map.of(
                "BSkyBlock", List.of("spawn_world"),
                "AcidIsland", List.of("spawn_world")));

        List<World> result = chat.getWorldsFromExtra("spawn_world");

        assertEquals(2, result.size());
        assertTrue(result.contains(bskyblockOverWorld));
        assertTrue(result.contains(acidOverWorld));
    }

    private static final String ON = "chat.placeholders.chat-on";
    private static final String OFF = "chat.placeholders.chat-off";

    private ChatListener enablePlaceholders() {
        ChatListener listener = new ChatListener(addon);
        WhiteBox.setInternalState(chat, "listener", listener);
        when(settings.getTeamChatGamemodes()).thenReturn(List.of("BSkyBlock"));
        when(settings.getIslandChatGamemodes()).thenReturn(List.of("BSkyBlock"));
        when(im.getIslandAt(any())).thenReturn(Optional.of(island));
        when(im.inTeam(bskyblockOverWorld, uuid)).thenReturn(true);
        when(bskyblock.inWorld(world)).thenReturn(true);
        when(player.isOnline()).thenReturn(true);
        chat.registerPlaceholders();
        return listener;
    }

    private String replace(String placeholder, User user) {
        ArgumentCaptor<PlaceholderReplacer> captor = ArgumentCaptor.forClass(PlaceholderReplacer.class);
        verify(plugin.getPlaceholdersManager()).registerPlaceholder(eq(bskyblock), eq(placeholder), anyString(),
                captor.capture());
        return captor.getValue().onReplace(user);
    }

    @Test
    void teamChatPlaceholder_followsToggle() {
        ChatListener listener = enablePlaceholders();
        assertEquals(OFF, replace("chat_team_on", User.getInstance(player)));

        listener.togglePlayerTeamChat(uuid);

        assertEquals(ON, replace("chat_team_on", User.getInstance(player)));
    }

    @Test
    void teamChatPlaceholder_noTeamInGameMode_isOff() {
        ChatListener listener = enablePlaceholders();
        listener.togglePlayerTeamChat(uuid);
        when(im.inTeam(bskyblockOverWorld, uuid)).thenReturn(false);

        assertEquals(OFF, replace("chat_team_on", User.getInstance(player)));
    }

    @Test
    void islandChatPlaceholder_followsToggle() {
        ChatListener listener = enablePlaceholders();
        assertEquals(OFF, replace("chat_island_on", User.getInstance(player)));

        listener.toggleIslandChat(island, player);

        assertEquals(ON, replace("chat_island_on", User.getInstance(player)));
    }

    @Test
    void islandChatPlaceholder_awayFromIsland_isOff() {
        ChatListener listener = enablePlaceholders();
        listener.toggleIslandChat(island, player);
        when(im.getIslandAt(any())).thenReturn(Optional.empty());

        assertEquals(OFF, replace("chat_island_on", User.getInstance(player)));
    }

    @Test
    void islandChatPlaceholder_otherGameMode_isOff() {
        ChatListener listener = enablePlaceholders();
        listener.toggleIslandChat(island, player);
        when(bskyblock.inWorld(world)).thenReturn(false);

        assertEquals(OFF, replace("chat_island_on", User.getInstance(player)));
    }

    @Test
    void islandChatPlaceholder_offlinePlayer_isOff() {
        ChatListener listener = enablePlaceholders();
        listener.toggleIslandChat(island, player);
        when(player.isOnline()).thenReturn(false);

        assertEquals(OFF, replace("chat_island_on", User.getInstance(player)));
    }

    @Test
    void placeholders_noUser_areEmpty() {
        enablePlaceholders();

        assertEquals("", replace("chat_team_on", null));
        assertEquals("", replace("chat_island_on", null));
    }

    @Test
    void placeholders_gameModeNotListed_notRegistered() {
        when(settings.getTeamChatGamemodes()).thenReturn(List.of("AcidIsland"));
        when(settings.getIslandChatGamemodes()).thenReturn(List.of("AcidIsland"));

        chat.registerPlaceholders();

        PlaceholdersManager phm = plugin.getPlaceholdersManager();
        verify(phm, never()).registerPlaceholder(any(), anyString(), anyString(), any());
    }
}
