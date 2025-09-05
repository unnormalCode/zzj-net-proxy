package com.zzj.server.session;

import com.zzj.common.entity.ProxyMessage;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.concurrent.GlobalEventExecutor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ConcurrentHashMap;

/**
 * @author zhangzhijie
 * @date 20250904
 * 通信session管理器
 */
@Slf4j
public class ActiveSession {

    private static ConcurrentHashMap<String, ChannelGroup> proxyClients = new ConcurrentHashMap(16);

    private static ConcurrentHashMap<String, String> requestChannelMap = new ConcurrentHashMap(32);


    public static boolean putActiveChannels(Channel proxyChannel, Channel remoteChannel) {
        String proxyChannelId = proxyChannel.id().asLongText();
        ChannelGroup channels;
        if (!proxyClients.containsKey(proxyChannelId)) {
            channels = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);
            channels.add(proxyChannel);
        } else {
            channels = proxyClients.get(proxyChannelId);
        }
        channels.add(remoteChannel);
        proxyClients.put(proxyChannelId, channels);
        requestChannelMap.put(remoteChannel.id().asLongText(), proxyChannelId);
        return true;
    }

    public static boolean removeInActiveChannels(String channelId) {
        if (proxyClients.containsKey(channelId)) {
            ChannelGroup channels = proxyClients.get(channelId);
            channels.close();
        } else if (requestChannelMap.containsKey(channelId)) {
            String proxyClientId = requestChannelMap.get(channelId);
            if (proxyClients.containsKey(proxyClientId)) {
                ChannelGroup channels = proxyClients.get(proxyClientId);
                channels.close(channel -> channel.id().asLongText().equals(channelId));
                requestChannelMap.remove(channelId);
            }
        }
        return true;
    }

    public static void writeAndFlush(ProxyMessage requestMsg, ChannelHandlerContext ctx) {
        String requestChannelId = requestMsg.getRequestChannelId();
        byte[] remoteMessage = requestMsg.getRemoteMessage();
        String proxyClientId = ctx.channel().id().asLongText();
        if (proxyClients.containsKey(proxyClientId)) {
            ChannelGroup channels = proxyClients.get(proxyClientId);
            channels.writeAndFlush(remoteMessage, channel -> channel.id().asLongText().equals(requestChannelId));
        }
    }
}
