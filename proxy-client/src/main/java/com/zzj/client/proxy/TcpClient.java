package com.zzj.client.proxy;

import com.zzj.common.utils.PropertyUtils;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.nio.NioSocketChannel;
import lombok.extern.slf4j.Slf4j;

/**
 * @author zhangzhijie
 * @date 20250904
 * 代理客户端
 */
@Slf4j
public class TcpClient {

    private Integer retryTime = Integer.valueOf(PropertyUtils.getProperty("proxy.target.retrytime"));

    public  Channel startClient(String clientName, String targetAddress, int serverPort, ChannelInitializer initializer) {
        Channel clientChannel = null;
        MultiThreadIoEventLoopGroup worker = new MultiThreadIoEventLoopGroup(NioIoHandler.newFactory());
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
                }catch (Exception e) {
                    log.warn("connect waring  {}",e.getMessage());
                }
                if (clientChannel != null) {
                    break;
                }
                retryTime--;
                log.info("try to connect address {} port {}，remaining {} times...",targetAddress, serverPort, retryTime);
                Thread.sleep(3000);
            }
            clientChannel.closeFuture().addListener((ChannelFutureListener) future -> {
                worker.shutdownGracefully();
            });
        } catch (Exception e) {
            log.error("create client failed,error : {}",e.getMessage());
            worker.shutdownGracefully();
        }
        return clientChannel;
    }
}
