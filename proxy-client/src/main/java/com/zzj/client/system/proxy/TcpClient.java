package com.zzj.client.system.proxy;

import com.zzj.common.utils.PropertyUtils;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * @author zhangzhijie
 * @date 20250904
 * 代理客户端
 */
@Slf4j
public class TcpClient {

    private static TcpClient instance;
    public synchronized static TcpClient getInstance() {
        if(instance == null) {
             instance = new TcpClient();
        }
        return instance;
    }

    private Integer staticRetryTime = Integer.valueOf(PropertyUtils.getProperty("proxy.target.retrytime"));

    public Channel startClient(String clientName, String targetAddress, int serverPort, ChannelInitializer initializer) {
        Channel clientChannel = null;
        MultiThreadIoEventLoopGroup worker = new MultiThreadIoEventLoopGroup(1,NioIoHandler.newFactory());
        Integer retryTime = staticRetryTime;
        try {
            Bootstrap client = new Bootstrap();
            client.group(worker);
            client.channel(NioSocketChannel.class);
            client.option(ChannelOption.SO_KEEPALIVE, true);
            client.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, PropertyUtils.getProperty("channelOption.connect_timeout_millis") == null ?
                    5000 : Integer.valueOf(PropertyUtils.getProperty("channelOption.connect_timeout_millis")));
            client.handler(initializer);
            while (retryTime > 0) {
                try {
                    clientChannel = client.connect(targetAddress, serverPort).sync().channel();
                } catch (Exception e) {
                    log.warn("connect waring  {}", e.getMessage());
                }
                if (clientChannel != null) {
                    break;
                }
                retryTime--;
                log.info("try to connect address {} port {}，remaining {} times...", targetAddress, serverPort, retryTime);
                Thread.sleep(1000);
            }
            clientChannel.closeFuture().addListener((ChannelFutureListener) future -> {
                worker.shutdownGracefully();
            });
        } catch (Exception e) {
            log.error("create client failed,error : {}", e.getMessage());
            worker.shutdownGracefully();
        }
        return clientChannel;
    }


    public Channel startClient(String targetAddress, String serverPortText, ChannelInitializer initializer) {
        Channel clientChannel = null;
        MultiThreadIoEventLoopGroup worker = new MultiThreadIoEventLoopGroup(1,NioIoHandler.newFactory());
        Integer retryTime = staticRetryTime;
        try {
            Bootstrap client = new Bootstrap();
            client.group(worker);
            client.channel(NioSocketChannel.class);
            client.option(ChannelOption.SO_KEEPALIVE, true);
            client.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, PropertyUtils.getProperty("channelOption.connect_timeout_millis") == null ?
                    5000 : Integer.valueOf(PropertyUtils.getProperty("channelOption.connect_timeout_millis")));
            client.handler(initializer);
            while (retryTime > 0) {
                try {
                    int serverPort = 80;
                    if (!StringUtil.isNullOrEmpty(serverPortText)) {
                        serverPort = Integer.valueOf(serverPortText);
                    }
                    clientChannel = client.connect(targetAddress, serverPort).sync().channel();
                } catch (Exception e) {
                    log.warn("connect waring  {}", e.getMessage());
                }
                if (clientChannel != null) {
                    break;
                }
                retryTime--;
                log.info("try to connect address {} port {}，remaining {} times...", targetAddress, serverPortText, retryTime);
                Thread.sleep(1000);
            }
            clientChannel.closeFuture().addListener((ChannelFutureListener) future -> {
                worker.shutdownGracefully();
            });
            log.info("client connect to server success,start register");
        } catch (Exception e) {
            log.error("create client failed,error : {}", e.getMessage());
            worker.shutdownGracefully();
        }
        return clientChannel;
    }
}
