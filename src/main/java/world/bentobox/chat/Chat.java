package world.bentobox.chat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.World;

import org.bukkit.event.player.AsyncPlayerChatEvent;
import world.bentobox.bentobox.api.addons.Addon;
import world.bentobox.bentobox.api.addons.GameModeAddon;
import world.bentobox.bentobox.api.configuration.Config;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.chat.commands.admin.AdminIslandChatSpyCommand;
import world.bentobox.chat.commands.admin.AdminTeamChatSpyCommand;
import world.bentobox.chat.commands.island.IslandChatCommand;
import world.bentobox.chat.commands.island.IslandTeamChatCommand;
import world.bentobox.chat.commands.island.IslandTeamMuteCommand;
import world.bentobox.chat.listeners.ChatListener;
import world.bentobox.chat.requesthandlers.IsTeamChatHandler;

/**
 * Provides Team/Island-Chat related features, commands and options.
 * @author Poslovitch, tastybento
 */
public class Chat extends Addon {

    // Settings and configuration
    public static Chat addon;
    private Settings settings;
    private Config<Settings> configObject = new Config<>(this, Settings.class);
    private Set<GameModeAddon> registeredGameModes;
    private ChatListener listener;
    private Optional<World> chatWorld;

    @Override
    public void onEnable() {

        addon = this;

        /* Config */
        // Save default config from config.yml
        saveDefaultConfig();

        // Load settings from config.yml
        loadSettings();
        configObject.saveConfigObject(settings);

        /* Setup */
        setupCommands();
        // Save default world
        chatWorld = getPlugin().getAddonsManager().getGameModeAddons().stream()
                .filter(gm -> settings.getDefaultChatGamemode().equalsIgnoreCase(gm.getDescription().getName()))
                .findFirst().map(GameModeAddon::getOverWorld);
        // Register listener
        listener = new ChatListener(this);
        // This manually registers the AsyncPlayerChatEvent with the priority from configuration
        Bukkit.getPluginManager().registerEvent(AsyncPlayerChatEvent.class, listener, getSettings().getEventPriority(), listener, getPlugin());
        // This will register the remaining events with @EventHandler annotation inside the listener
        this.registerListener(listener);

        // Register request handlers
        registerRequestHandler(new IsTeamChatHandler(this));

        registerPlaceholders();
    }

    void registerPlaceholders() {
        getPlugin().getAddonsManager().getGameModeAddons().forEach(gameModeAddon -> {
            if (settings.getTeamChatGamemodes().contains(gameModeAddon.getDescription().getName())) {
                getPlugin().getPlaceholdersManager().registerPlaceholder(gameModeAddon, "chat_team_on",
                        "Whether the player has team chat on or off",
                        user -> user == null ? "" : getStatus(user, listener.isTeamChat(user.getUniqueId())
                                && getIslands().inTeam(gameModeAddon.getOverWorld(), user.getUniqueId())));
            }

            if (settings.getIslandChatGamemodes().contains(gameModeAddon.getDescription().getName())) {
                getPlugin().getPlaceholdersManager().registerPlaceholder(gameModeAddon, "chat_island_on",
                        "Whether the player has island chat on or off for the island they are standing on",
                        user -> user == null ? "" : getStatus(user, user.isOnline()
                                && gameModeAddon.inWorld(user.getWorld())
                                && listener.getActiveIslandChat(user.getPlayer()).isPresent()));
            }
        });
    }

    private String getStatus(User user, boolean on) {
        return user.getTranslation(on ? "chat.placeholders.chat-on" : "chat.placeholders.chat-off");
    }

    private void setupCommands() {
        getPlugin().getAddonsManager().getGameModeAddons().forEach(gameModeAddon -> {
            if (settings.getTeamChatGamemodes().contains(gameModeAddon.getDescription().getName())) {
                log("Hooking team chat into " + gameModeAddon.getDescription().getName());
                gameModeAddon.getPlayerCommand().ifPresent(c -> new IslandTeamChatCommand(this, c, "teamchat"));
                gameModeAddon.getPlayerCommand().ifPresent(c -> new IslandTeamMuteCommand(this, c, "muteteamchat"));
                gameModeAddon.getAdminCommand().ifPresent(c -> new AdminTeamChatSpyCommand(this, c, "teamchatspy"));
                registeredGameModes.add(gameModeAddon);
            }

            if (settings.getIslandChatGamemodes().contains(gameModeAddon.getDescription().getName())) {
                log("Hooking island chat into " + gameModeAddon.getDescription().getName());
                gameModeAddon.getPlayerCommand().ifPresent(playerCommand -> new IslandChatCommand(this, playerCommand, "chat"));
                gameModeAddon.getAdminCommand().ifPresent(playerCommand -> new AdminIslandChatSpyCommand(this, playerCommand, "chatspy"));
                registeredGameModes.add(gameModeAddon);
            }
        });
    }

    @Override
    public void onDisable() {
        // We shall do nothing (for now).
    }

    @Override
    public void onReload() {
        loadSettings();
    }

    /**
     * Check if chat is active in world
     * @param world - world to check
     * @return true if chat is active in this world
     */
    public boolean isRegisteredGameWorld(World world) {
        return registeredGameModes.parallelStream().anyMatch(gmw -> gmw.inWorld(world));
    }

    /**
     * Get the game mode overworlds for team chat based on extra chat worlds configuration.
     * If a world is listed as an extra chat world for one or more game modes, this returns
     * the overworlds of those game modes.
     * @param worldName - the world name to check
     * @return list of game mode overworlds that have this world listed as extra
     */
    public List<World> getWorldsFromExtra(String worldName) {
        Map<String, List<String>> extraWorlds = settings.getExtraChatWorlds();
        List<World> result = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : extraWorlds.entrySet()) {
            if (entry.getValue().stream().anyMatch(worldName::equalsIgnoreCase)) {
                getPlugin().getAddonsManager().getGameModeAddons().stream()
                        .filter(gm -> entry.getKey().equalsIgnoreCase(gm.getDescription().getName()))
                        .findFirst()
                        .map(GameModeAddon::getOverWorld)
                        .ifPresent(result::add);
            }
        }
        return result;
    }


    /**
     * Loads the Settings from the config.
     * Disables the addon in case it couldn't be done.
     */
    private void loadSettings() {
        registeredGameModes = new HashSet<>();
        settings = configObject.loadConfigObject();
        if (settings == null) {
            logError("Chat could not load the settings from its config.yml file. Disabling...");
            setState(State.DISABLED);
        }
    }

    public Settings getSettings() {
        return settings;
    }

    /**
     * @return the listener
     */
    public ChatListener getListener() {
        return listener;
    }

    /**
     * @param listener the listener to set
     */
    public void setListener(ChatListener listener) {
        this.listener = listener;
    }

    /**
     * @return the chatWorld
     */
    public Optional<World> getChatWorld() {
        return chatWorld;
    }
}
