package com.zzj.client.system.handler;

import com.zzj.client.system.session.ActiveSession;
import com.zzj.common.contants.ProxyContants;
import com.zzj.common.entity.ProxyMessage;
import com.zzj.common.handler.CommonProxyHandler;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * @author zhangzhijie
 * @date 20250904
 * 真实请求客户端处理器
 */
@Slf4j
public class LocalClientHandler extends CommonProxyHandler {

    private Channel proxyServerChannel;

    public LocalClientHandler(Channel proxyServerChannel) {
        this.proxyServerChannel = proxyServerChannel;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        byte[] msgBytes = (byte[]) msg;
        ProxyMessage proxyMessage = new ProxyMessage();
        proxyMessage.setMessageType(ProxyContants.MESSAGE_TYPE_PROXY_DATA_RESPONSE);
        proxyMessage.setRemoteMessage(msgBytes);
        String localChannleId = ctx.channel().id().asLongText();
        String requestChannleId = ActiveSession.getRequestChannelId(localChannleId);
        if (!StringUtil.isNullOrEmpty(requestChannleId)) {
            proxyMessage.setRequestChannelId(requestChannleId);
            proxyServerChannel.writeAndFlush(proxyMessage);
        }
    }
}
