package com.zzj.server;

import com.zzj.common.codec.ProxyFrameDecoder;
import com.zzj.common.codec.ProxyMessageCodec;
import com.zzj.common.contants.ProxyContants;
import com.zzj.common.utils.PropertyUtils;
import com.zzj.server.http.handler.HttpServerInitializer;
import com.zzj.server.proxy.handler.ProxyServerHandler;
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
        TcpServer tcpServer = new TcpServer();
        startProxyServer(tcpServer);
        startHttpServer(tcpServer);
    }

    private static void startHttpServer(TcpServer tcpServer) {
        Channel httpServer = new TcpServer().startServer(ProxyContants.SERVER_HTTP_NAME,
                Integer.valueOf(PropertyUtils.getProperty("server.http.port")), new HttpServerInitializer());
        log.info("httpServer started,server detail {}", httpServer);
    }

    private static void startProxyServer(TcpServer tcpServer) {
        Channel proxyServer = new TcpServer().startServer(ProxyContants.SERVER_PROXY_NAME,
                Integer.valueOf(PropertyUtils.getProperty("server.port")),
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
