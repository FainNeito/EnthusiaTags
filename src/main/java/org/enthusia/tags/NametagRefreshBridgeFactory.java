package org.enthusia.tags;

import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.function.Consumer;
import java.util.function.Supplier;

final class NametagRefreshBridgeFactory {
    static final String UNAVAILABLE_WARNING = "UnlimitedNametags is absent or incompatible; selected tags remain stored and manageable, but will not appear above players until a compatible nametag consumer is installed.";

    private NametagRefreshBridgeFactory() {
    }

    static NametagRefreshBridge create(JavaPlugin plugin) {
        Consumer<String> warningLogger = plugin.getLogger()::warning;
        if (!providerEnabled(plugin.getServer().getPluginManager())) {
            return unavailable(warningLogger, null);
        }
        try {
            return new FailSafeNametagRefreshBridge(new UnlimitedNametagsBridge(), warningLogger);
        } catch (LinkageError | RuntimeException ex) {
            return unavailable(warningLogger, ex);
        }
    }

    static boolean providerEnabled(PluginManager plugins) {
        // Match the current Paper descriptor exactly; older builds used a lowercase "t".
        return plugins.isPluginEnabled("UnlimitedNameTags") || plugins.isPluginEnabled("UnlimitedNametags");
    }

    static NametagRefreshBridge create(boolean dependencyEnabled,
                                        Supplier<NametagRefreshBridge> bridgeFactory,
                                        Consumer<String> warningLogger) {
        if (!dependencyEnabled) {
            return unavailable(warningLogger, null);
        }
        try {
            return new FailSafeNametagRefreshBridge(bridgeFactory.get(), warningLogger);
        } catch (LinkageError | RuntimeException ex) {
            return unavailable(warningLogger, ex);
        }
    }

    static String unavailableMessage(Throwable cause) {
        String detail = cause == null ? "" : " Cause: " + cause.getClass().getSimpleName()
            + (cause.getMessage() == null ? "" : ": " + cause.getMessage());
        return UNAVAILABLE_WARNING + detail;
    }

    private static NametagRefreshBridge unavailable(Consumer<String> warningLogger, Throwable cause) {
        warningLogger.accept(unavailableMessage(cause));
        return NoOpNametagRefreshBridge.INSTANCE;
    }
}
