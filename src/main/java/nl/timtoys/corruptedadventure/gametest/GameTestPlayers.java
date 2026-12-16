package nl.timtoys.corruptedadventure.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameType;

import java.util.UUID;

/**
 * A mock player that is really in survival. Vanilla's {@code makeMockServerPlayerInLevel} answers {@code isCreative()}
 * with true whatever its game mode, so a dose that raises a meter (salted jerky) does nothing to it; this one is built
 * the same way, without that override. It leaves with its test.
 */
final class GameTestPlayers {
    private GameTestPlayers() {
    }

    static ServerPlayer survival(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "test-survival-player"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        helper.testInfo.addListener(new Leaving(player.getUUID()));
        return player;
    }

    static void remove(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    /**
     * Takes a test's player out when the test is over, however it ended: a failed test never reaches its own clean-up,
     * and a survival player left behind stays near the dungeons, arenas and mobs of the tests round it.
     */
    private record Leaving(UUID player) implements GameTestListener {
        @Override
        public void testStructureLoaded(GameTestInfo test) {
        }

        @Override
        public void testPassed(GameTestInfo test, GameTestRunner runner) {
            leave(test);
        }

        @Override
        public void testFailed(GameTestInfo test, GameTestRunner runner) {
            leave(test);
        }

        @Override
        public void testAddedForRerun(GameTestInfo oldTest, GameTestInfo newTest, GameTestRunner runner) {
        }

        /** By id: a respawn made a new player of it. */
        private void leave(GameTestInfo test) {
            PlayerList players = test.getLevel().getServer().getPlayerList();
            ServerPlayer left = players.getPlayer(player);
            if (left != null) {
                players.remove(left);
            }
        }
    }
}
