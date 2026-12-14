package org.enthusia.tags.rewards;

import net.luckperms.api.context.ImmutableContextSet;
import net.luckperms.api.model.data.DataMutateResult;
import net.luckperms.api.model.data.NodeMap;
import net.luckperms.api.model.user.User;
import net.luckperms.api.model.user.UserManager;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.types.PermissionNode;
import org.bukkit.plugin.java.JavaPlugin;
import org.enthusia.tags.PerformanceMonitor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RewardCommandDeliveryTest {
    private final UUID id = UUID.randomUUID();
    private static final String KEY = "arm.member.limit.market1";
    private static final String COMMAND = "lp user %player% permission set " + KEY + " true";

    @Test void allBundledPermissionCommandsUseUuidNotNameWithoutFingerprintMigration() throws Exception {
        var templates = Files.readAllLines(Path.of("src/main/resources/rewards.yml")).stream().map(String::trim)
            .filter(s -> s.startsWith("id: \"lp user ")).map(s -> s.substring(5,s.length()-1)).toList();
        assertEquals(70, templates.size()); // 6 existing grants + 64 cosmetic-only unlocks
        for (String template : templates) {
            assertTrue(RewardCommandDelivery.execute(id,"UntrustedName",template,(uuid, node) -> {
                assertEquals(id,uuid); assertTrue(template.endsWith(" " + node + " true"));
                return RewardCommandDelivery.Result.verified("proof");
            }, cmd -> fail("Console fallback is forbidden")).delivered());
        }
    }

    @Test void normalizationKeepsExactAsciiGrantRecognitionAndDoesNotRewriteOtherCommands() {
        var allowed = RewardCommandDelivery.execute(id, "ActualPlayer",
            "LP USER %PLAYER% PERMISSION SET ARM.MEMBER.LIMIT.MARKET1 TRUE", (uuid, node) -> {
                assertEquals(id, uuid);
                assertEquals(KEY, node);
                return RewardCommandDelivery.Result.verified("proof");
            }, command -> fail("Exact ASCII grant must not use console"));
        assertTrue(allowed.delivered());

        var other = RewardCommandDelivery.execute(id, "ActualPlayer",
            "LP USER %player% PERMISSION SET ARM.\u212A TRUE",
            (uuid, node) -> fail("Unicode canonicalization must not create a permission grant"),
            command -> {
                assertEquals("LP USER ActualPlayer PERMISSION SET ARM.\u212A TRUE", command);
                return true;
            });
        assertTrue(other.review());
    }

    @Test void genericAcceptanceRejectionAndExceptionAllRequireVerification() {
        for (boolean response : List.of(false,true)) {
            var result=RewardCommandDelivery.execute(id,"Player","give %player% diamond",(u,n)->fail(),cmd->{
                assertEquals("give Player diamond",cmd); return response;
            });
            assertTrue(result.review()); assertFalse(result.delivered());
        }
        assertTrue(RewardCommandDelivery.execute(id,"Player","give %player% diamond",(u,n)->fail(),cmd->{
            throw new IllegalStateException("after dispatch");
        }).review());
        assertFalse(RewardCommandDelivery.execute(id,"Player","give %player% diamond",(u,n)->fail(),cmd->null).review());
        assertTrue(RewardCommandDelivery.execute(id,"Player",COMMAND,(u,n)->{ throw new NoClassDefFoundError(); },
            cmd->fail("Must not fall back to console")).review());
    }

    private PermissionNode node(boolean value, boolean permanent, boolean global) {
        PermissionNode n=mock(PermissionNode.class); ImmutableContextSet contexts=mock(ImmutableContextSet.class);
        when(n.getKey()).thenReturn(KEY); when(n.getValue()).thenReturn(value);
        when(n.getContexts()).thenReturn(contexts); when(contexts.isEmpty()).thenReturn(global);
        when(n.hasExpiry()).thenReturn(!permanent); return n;
    }
    private User user(UUID uuid, List<Node> nodes) {
        User u=mock(User.class); NodeMap data=mock(NodeMap.class); when(u.data()).thenReturn(data);
        when(u.getUniqueId()).thenReturn(uuid); when(data.toCollection()).thenReturn(nodes); return u;
    }

    @Test void requiresAcknowledgedSaveThenMatchingDirectGlobalPermanentNode() {
        var yes=node(true,true,true);
        for (String scenario : List.of("ok","absent","contextual","temporary","denied","other-uuid","save-failed")) {
            var nodes=new ArrayList<Node>(); var u=user(id,nodes);
            when(u.data().add(yes)).thenAnswer(inv -> { nodes.add(yes); return DataMutateResult.SUCCESS; });
            var readback=switch(scenario) {
                case "absent" -> user(id,List.of()); case "contextual" -> user(id,List.of(node(true,true,false)));
                case "temporary" -> user(id,List.of(node(true,false,true))); case "other-uuid" -> user(UUID.randomUUID(),List.of(yes));
                case "denied" -> user(id,List.of(yes,node(false,true,true))); default -> user(id,List.of(yes));
            };
            UserManager manager=mock(UserManager.class);
            when(manager.loadUser(id)).thenReturn(CompletableFuture.completedFuture(u),CompletableFuture.completedFuture(readback));
            when(manager.saveUser(u)).thenReturn(scenario.equals("save-failed")
                ? CompletableFuture.failedFuture(new IllegalStateException("store unavailable")) : CompletableFuture.completedFuture(null));
            var result=LuckPermsRewardGrant.grant(manager,id,KEY,k->yes);
            assertEquals(scenario.equals("ok"),result.delivered(),scenario);
            assertEquals(!scenario.equals("ok"),result.review(),scenario);
            verify(manager).saveUser(u);
        }
    }

    @Test void preexistingDirectDenyIsNotOverwrittenAndCachedOwnershipIsNotSufficient() {
        for(boolean positive : List.of(false,true)) {
            var u=user(id,List.of(node(positive,true,true))); var m=mock(UserManager.class);
            when(m.loadUser(id)).thenReturn(CompletableFuture.completedFuture(u));
            when(m.saveUser(u)).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("not persisted")));
            var result=LuckPermsRewardGrant.grant(m,id,KEY,k->fail("do not overwrite"));
            assertFalse(result.delivered()); assertTrue(result.review());
            verify(m,times(positive?1:0)).saveUser(u);
        }
    }

    @Test void acceptedGenericCommandStaysUnclaimedAndIsNotDispatchedAfterRestart(@TempDir Path dir) throws Exception {
        String cmd="give %player% diamond"; var calls=new AtomicInteger();
        var action=new RewardAction("r1",RewardActionType.COMMAND,cmd,0,null,null,0,null,List.of(),true);
        var def=new RewardDefinition("reward","Reward",List.of(),null,List.of(),List.of(action),"playtime");
        for (int i=0;i<2;i++) {
            var storage=new RewardStorage(dir.resolve("rewards.db").toFile(),new PerformanceMonitor(null));
            storage.init();
            try {
                var plugin=mock(JavaPlugin.class); when(plugin.getLogger()).thenReturn(Logger.getLogger("reward-command-test"));
                var service=spy(new RewardService(plugin,null,null,new PerformanceMonitor(null),storage));
                doReturn(true).when(service).isAvailable(); service.preloadPlayerBlocking(id);
                doAnswer(inv -> RewardCommandDelivery.execute(id,"Player",cmd,(u,n)->fail(),c->{ calls.incrementAndGet(); return true; }))
                    .when(service).deliverRewardCommand(id,"Player",cmd);
                assertEquals(RewardClaimResult.RECONCILIATION_REQUIRED,service.claimInternal(id,"Player",def,null));
                assertTrue(storage.loadNow(id).claims().isEmpty());
                assertEquals(RewardStatus.REQUIRES_RECONCILIATION,storage.loadActionLedgerNow(id,"reward").get("r1").status());
            } finally { storage.close(); }
        }
        assertEquals(1,calls.get());
    }
}
