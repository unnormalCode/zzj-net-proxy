package com.zzj.server.proxy;

import com.zzj.common.utils.PropertyUtils;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import lombok.extern.slf4j.Slf4j;

/**
 * @author zhangzhijie
 * @date 20250904
 * 代理服务端
 */
@Slf4j
public class TcpServer {


    public synchronized Channel startServer(String serverName, int port, ChannelInitializer initializer) {
        MultiThreadIoEventLoopGroup boss = new MultiThreadIoEventLoopGroup(1,NioIoHandler.newFactory());
        MultiThreadIoEventLoopGroup worker = new MultiThreadIoEventLoopGroup(1,NioIoHandler.newFactory());
//        NioEventLoopGroup boss = new NioEventLoopGroup(1);
//        NioEventLoopGroup worker = new NioEventLoopGroup(1);
        Channel serverChannel = null;
        try {
            ServerBootstrap server = new ServerBootstrap();
            server.group(boss, worker);
            server.channel(NioServerSocketChannel.class);

            server.option(ChannelOption.SO_BACKLOG, PropertyUtils.getProperty("channelOption.so_backlog") == null ?
                    128 : Integer.valueOf(PropertyUtils.getProperty("channelOption.so_backlog")));

            server.childOption(ChannelOption.SO_KEEPALIVE, PropertyUtils.getProperty("channelOption.so_keepalive") == null ?
                    true : Boolean.valueOf(PropertyUtils.getProperty("channelOption.so_keepalive")));

            server.childOption(ChannelOption.TCP_NODELAY, PropertyUtils.getProperty("channelOption.tcp_nodelay") == null ?
                    true : Boolean.valueOf(PropertyUtils.getProperty("channelOption.tcp_nodelay")));

            server.childHandler(initializer);

            serverChannel = server.bind(port).sync().channel();
            log.info("server {} started on port {}", serverName, port);
            serverChannel.closeFuture().addListener((ChannelFuture future) -> {
                log.info("server {} stopped,release port {}", serverName, port);
                boss.shutdownGracefully();
                worker.shutdownGracefully();
            });
        } catch (Exception e) {
            log.error("close server  {}", e.getMessage());
            boss.shutdownGracefully();
            worker.shutdownGracefully();
        }
        return serverChannel;
    }

}
