package com.zzj.client.handler;

import com.zzj.client.proxy.TcpClient;
import com.zzj.client.session.ActiveSession;
import com.zzj.common.contants.ProxyContants;
import com.zzj.common.entity.ProxyMessage;
import com.zzj.common.handler.CommonProxyHandler;
import com.zzj.common.utils.PropertyUtils;
import io.netty.channel.*;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.bytes.ByteArrayDecoder;
import io.netty.handler.codec.bytes.ByteArrayEncoder;
import lombok.extern.slf4j.Slf4j;

/**
 * @author zhangzhijie
 * @date 20250904
 * 代理客户端处理器
 */
@Slf4j
public class ProxyClientHandler extends CommonProxyHandler {

    TcpClient localClient = new TcpClient();

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        ProxyMessage registerMsg = new ProxyMessage();
        registerMsg.setMessageType(ProxyContants.MESSAGE_TYPE_CONNECT);
        registerMsg.setToken(PropertyUtils.getProperty("server.token"));
        registerMsg.setConnectMessage(PropertyUtils.getProperty("server.remote.port"));
        ctx.writeAndFlush(registerMsg);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        super.exceptionCaught(ctx, cause);
    }


    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {

    }


    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        ProxyMessage proxyMessage = (ProxyMessage) msg;
        byte messageType = proxyMessage.getMessageType();
        if (ProxyContants.MESSAGE_TYPE_CONNECT_RESPONSE == messageType) {
            if (!proxyMessage.isRequestSuccess()) {
                log.warn("connect to server error : {}", proxyMessage.getErrorMessage());
                ctx.close();
            } else {
                log.info("connect to server success");
            }
        } else if (ProxyContants.MESSAGE_TYPE_CONNECT == messageType) {
            createLocalClient(ctx, proxyMessage);
        } else if (ProxyContants.MESSAGE_TYPE_DISCONNECT == messageType) {
            String requestChannelId = proxyMessage.getRequestChannelId();
            ActiveSession.removeRequestChannel(requestChannelId);
        } else if (ProxyContants.MESSAGE_TYPE_PROXY_DATA == messageType) {
            ActiveSession.writeAndFlush(proxyMessage);
        }
    }

    private void disconnectChannel(Channel channel, ProxyMessage proxyMessage) {
        String requestChannelId = proxyMessage.getRequestChannelId();
        ProxyMessage disconnectMsg = new ProxyMessage();
        disconnectMsg.setMessageType(ProxyContants.MESSAGE_TYPE_DISCONNECT);
        disconnectMsg.setRequestChannelId(requestChannelId);
        channel.writeAndFlush(disconnectMsg);
        ActiveSession.removeRequestChannel(requestChannelId);
    }

    private void createLocalClient(ChannelHandlerContext ctx, ProxyMessage proxyMessage) {
        Channel localChannel = localClient.startClient(ProxyContants.CLIENT_REMOTE_NAME, PropertyUtils.getProperty("proxy.target.address"),
                Integer.valueOf(PropertyUtils.getProperty("proxy.target.port")), new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) throws Exception {
                        ChannelPipeline pipeline = ch.pipeline();
                        pipeline.addLast(new ByteArrayDecoder());
                        pipeline.addLast(new ByteArrayEncoder());
                        pipeline.addLast(new LocalClientHandler(ctx.channel()));
                    }
                });
        if (localChannel != null) {
            log.info("create request client success : {}", localChannel);
            localChannel.closeFuture().addListener((ChannelFutureListener) future -> {
                log.info("request channel closed,disconnect remote channel {} ",proxyMessage.getRequestChannelId());
                disconnectChannel(ctx.channel(), proxyMessage);
            });
            ActiveSession.addRequestChannel(localChannel, proxyMessage.getRequestChannelId());
        } else {
            log.info("create request client failed，release remote channel {}", proxyMessage.getRequestChannelId());
            ProxyMessage disconnectMsg = new ProxyMessage();
            disconnectMsg.setMessageType(ProxyContants.MESSAGE_TYPE_DISCONNECT);
            disconnectMsg.setRequestChannelId(proxyMessage.getRequestChannelId());
            ctx.writeAndFlush(disconnectMsg);
        }
    }
}
