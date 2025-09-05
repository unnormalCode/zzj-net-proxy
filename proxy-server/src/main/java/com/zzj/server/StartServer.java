package com.zzj.server;

import com.zzj.common.codec.ProxyFrameDecoder;
import com.zzj.common.codec.ProxyMessageCodec;
import com.zzj.common.contants.ProxyContants;
import com.zzj.common.utils.PropertyUtils;
import com.zzj.server.handler.ProxyServerHandler;
import com.zzj.server.proxy.TcpServer;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.extern.slf4j.Slf4j;

/**
 * 服务端启动类
 */
@Slf4j
public class StartServer {

    public static void main(String[] args) {
        Channel proxyServer = new TcpServer().startServer(ProxyContants.SERVER_PROXY_NAME,
                PropertyUtils.getProperty("server.port") == null ?
                        ProxyContants.SERVER_PROXY_PORT : Integer.valueOf(PropertyUtils.getProperty("server.port")),
                new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) throws Exception {
                        ChannelPipeline pipeline = ch.pipeline();
                        pipeline.addLast(new IdleStateHandler(60, 30, 0));
                        pipeline.addLast(new ProxyFrameDecoder());
                        pipeline.addLast(new ProxyMessageCodec());
                        pipeline.addLast(new ProxyServerHandler());
                    }
                });
        log.info("proxyServer started,server detail {}", proxyServer);
    }
}
