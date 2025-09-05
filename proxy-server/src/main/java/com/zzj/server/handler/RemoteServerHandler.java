package com.zzj.server.handler;

import com.zzj.common.contants.ProxyContants;
import com.zzj.common.entity.ProxyMessage;
import com.zzj.common.handler.CommonProxyHandler;
import com.zzj.server.session.ActiveSession;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import lombok.extern.slf4j.Slf4j;


/**
 * @author zhangzhijie
 * @date 20250904
 * 真实请求处理器
 */
@Slf4j
public class RemoteServerHandler extends CommonProxyHandler {

    private Channel proxyClientChannel;


    public RemoteServerHandler(Channel proxyClientChannel) {
        this.proxyClientChannel = proxyClientChannel;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        Channel realRequestChannel = ctx.channel();
        ProxyMessage proxyMessage = new ProxyMessage();
        proxyMessage.setMessageType(ProxyContants.MESSAGE_TYPE_CONNECT);
        proxyMessage.setRequestChannelId(realRequestChannel.id().asLongText());
        proxyClientChannel.writeAndFlush(proxyMessage);
        ActiveSession.putActiveChannels(proxyClientChannel, realRequestChannel);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        Channel realRequestChannel = ctx.channel();
        ProxyMessage proxyMessage = new ProxyMessage();
        proxyMessage.setMessageType(ProxyContants.MESSAGE_TYPE_DISCONNECT);
        proxyMessage.setRequestChannelId(realRequestChannel.id().asLongText());
        proxyClientChannel.writeAndFlush(proxyMessage);
        ActiveSession.removeInActiveChannels(realRequestChannel.id().asLongText());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        super.exceptionCaught(ctx, cause);
        channelInactive(ctx);
        ctx.close();
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        byte[] msgBytes = (byte[]) msg;
        ProxyMessage proxyMessage = new ProxyMessage();
        proxyMessage.setMessageType(ProxyContants.MESSAGE_TYPE_PROXY_DATA);
        proxyMessage.setRemoteMessage(msgBytes);
        proxyMessage.setRequestChannelId(ctx.channel().id().asLongText());
        proxyClientChannel.writeAndFlush(proxyMessage);
    }
}
