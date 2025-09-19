package com.zzj.client.system;

import com.zzj.client.system.handler.ProxyClientHandler;
import com.zzj.client.system.proxy.TcpClient;
import com.zzj.common.codec.ProxyFrameDecoder;
import com.zzj.common.codec.ProxyMessageCodec;
import com.zzj.common.contants.ProxyContants;
import com.zzj.common.utils.PropertyUtils;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.extern.slf4j.Slf4j;

/**
 * @author zhangzhijie
 * @date 20250904
 * 启动类
 */
@Slf4j
public class StartClient {

    StringBuffer sbf = new StringBuffer();

    public static void main(String[] args) {
        Channel clientChannle = new TcpClient().startClient(ProxyContants.CLIENT_PROXY_NAME, PropertyUtils.getProperty("server.address"),
                Integer.valueOf(PropertyUtils.getProperty("server.port")), new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) throws Exception {
                        ChannelPipeline pipeline = ch.pipeline();
                        pipeline.addLast(new IdleStateHandler(60, 30, 0));
                        pipeline.addLast(new ProxyFrameDecoder());
                        pipeline.addLast(new ProxyMessageCodec());
                        pipeline.addLast(new ProxyClientHandler());
                    }
                });
        log.info("proxyClient started,client detail {}", clientChannle);
    }
}
