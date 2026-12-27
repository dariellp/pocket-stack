package pocket;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import io.netty.util.ReferenceCountUtil;
import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;

// Test mod only. Delay inbound play packets after login without adding a listener
// or modifying the production mod. All packets stay on the client's Netty loop.
final class GuestDelay extends ChannelDuplexHandler {
    static final int MILLIS = Math.max(100, Math.min(500, Integer.getInteger("pocketstack.delay", 300)));
    volatile long opened, delivered, closed;
    volatile int opens;

    static GuestDelay install(Minecraft mc) throws ReflectiveOperationException {
        if (!Boolean.getBoolean("pocketstack.disposable") || !Boolean.getBoolean("pocketstack.shared"))
            throw new IllegalStateException("Only for disposable multiplayer fixtures");
        var connection = mc.getConnection().getConnection();
        var field = Connection.class.getDeclaredField("channel");
        field.setAccessible(true);
        Channel channel = (Channel) field.get(connection);
        if (!(channel.remoteAddress() instanceof InetSocketAddress address)
                || !address.getAddress().isLoopbackAddress()) throw new IllegalStateException("Local test only");
        var latency = new GuestDelay();
        channel.eventLoop().submit(() -> {
            var pipeline = channel.pipeline();
            pipeline.addBefore(pipeline.context(connection).name(), "pocket-test-latency", latency);
        }).syncUninterruptibly();
        return latency;
    }

    @Override public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (msg instanceof ClientboundOpenScreenPacket) {
            opened = System.currentTimeMillis();
            opens++;
        }
        ctx.executor().schedule(() -> {
            if (!ctx.channel().isActive()) {
                ReferenceCountUtil.release(msg);
                return;
            }
            if (msg instanceof ClientboundOpenScreenPacket) delivered = System.currentTimeMillis();
            ctx.fireChannelRead(msg);
        }, MILLIS, TimeUnit.MILLISECONDS);
    }

    @Override public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
        if (msg instanceof ServerboundContainerClosePacket && opens > 0) closed = System.currentTimeMillis();
        super.write(ctx, msg, promise);
    }
}
