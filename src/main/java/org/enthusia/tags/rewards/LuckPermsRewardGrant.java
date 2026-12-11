package org.enthusia.tags.rewards;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.model.user.UserManager;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.types.PermissionNode;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

/** Optional dependency, entered only from the asynchronous claim worker. No name lookup or proxy/user command. */
final class LuckPermsRewardGrant {
    private LuckPermsRewardGrant() {}

    static RewardCommandDelivery.Result grant(UUID id, String permission) {
        final LuckPerms api;
        try { api = LuckPermsProvider.get(); }
        catch (IllegalStateException | LinkageError ex) {
            return RewardCommandDelivery.Result.notAttempted("LuckPerms unavailable; no permission grant attempted");
        }
        return grant(api.getUserManager(), id, permission, key -> PermissionNode.builder(key).value(true).build());
    }

    static RewardCommandDelivery.Result grant(UserManager users, UUID id, String permission, Function<String, Node> makeNode) {
        boolean mayHaveChanged = false;
        try {
            User user = users.loadUser(id).get(8, TimeUnit.SECONDS);
            if (user == null || !id.equals(user.getUniqueId())) {
                return RewardCommandDelivery.Result.notAttempted("LuckPerms did not return the requested UUID");
            }
            if (hasDirectDeny(user, permission)) {
                return RewardCommandDelivery.Result.held("Explicit permission denial present for " + permission + "; left unchanged");
            }
            if (!owns(user, permission)) {
                mayHaveChanged = true;
                if (!user.data().add(makeNode.apply(permission)).wasSuccessful() && !owns(user, permission)) {
                    return RewardCommandDelivery.Result.held("LuckPerms did not confirm adding the exact node " + permission);
                }
            }
            // Even an existing positive node may be an unsaved mutation; never finalize from cached presence alone.
            mayHaveChanged = true;
            users.saveUser(user).get(8, TimeUnit.SECONDS);
            User reloaded = users.loadUser(id).get(8, TimeUnit.SECONDS);
            if (reloaded != null && id.equals(reloaded.getUniqueId()) && owns(reloaded, permission) && !hasDirectDeny(reloaded, permission)) {
                return RewardCommandDelivery.Result.verified("LuckPerms save acknowledged and permanent direct node verified: " + permission);
            }
            return RewardCommandDelivery.Result.held("LuckPerms save acknowledged without matching direct node: " + permission);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException | RuntimeException | LinkageError ex) {
            // A timed-out external operation may still complete. No automatic replay after possible mutation.
        }
        return mayHaveChanged
            ? RewardCommandDelivery.Result.held("LuckPerms mutation or save uncertain for " + permission)
            : RewardCommandDelivery.Result.notAttempted("LuckPerms unavailable before permission mutation for " + permission);
    }

    private static boolean hasDirectDeny(User user, String permission) {
        return user.data().toCollection().stream().anyMatch(n -> n instanceof PermissionNode
            && permission.equals(n.getKey()) && !n.getValue() && n.getContexts().isEmpty());
    }

    private static boolean owns(User user, String permission) {
        return user.data().toCollection().stream().anyMatch(n -> n instanceof PermissionNode
            && permission.equals(n.getKey()) && n.getValue() && n.getContexts().isEmpty() && !n.hasExpiry());
    }
}
