package com.zzj.server.proxy.session;

import com.zzj.common.entity.ProxyMessage;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelId;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.concurrent.GlobalEventExecutor;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author zhangzhijie
 * @date 20250904
 * 通信session管理器
 */
@Slf4j
public class ActiveSession {

    /**
     * 代理客户端集合
     */
    private static ChannelGroup proxyChannels = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);

    public static ChannelGroup getProxyChannels() {
        return proxyChannels;
    }

    /**
     * 代理客户端创建的真实请求服务
     */
    private static ConcurrentHashMap<String, ChannelGroup> proxyClients = new ConcurrentHashMap(16);

    public static ChannelGroup getProxyClients(String channelId) {
        if (!StringUtil.isNullOrEmpty(channelId)) {
            return proxyClients.get(channelId);
        } else {
            ChannelGroup list = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);
            Set<Map.Entry<String, ChannelGroup>> entries = proxyClients.entrySet();
            Iterator<Map.Entry<String, ChannelGroup>> iterator = entries.iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, ChannelGroup> next = iterator.next();
                list.addAll(next.getValue());
            }
            return list;
        }
    }

    /**
     * 真实请求的通道管理
     */
    private static ConcurrentHashMap<String, String> requestChannelMap = new ConcurrentHashMap(32);

    /**
     * 管理代理客户端的数据传输的加密方式
     */
    private static ConcurrentHashMap<String, String> channelDecodeType = new ConcurrentHashMap(32);

    public static String getChannelDecodeType(String channelId) {

        return channelDecodeType.get(channelId);
    }

    public static boolean addProxyChannels(Channel proxyChannel, String decodeType) {
        log.info("新增客户端连接，客户端信息为 {}", proxyChannel);
        proxyChannels.add(proxyChannel);
        channelDecodeType.put(proxyChannel.id().asLongText(), decodeType);
        return true;
    }

    public static boolean validChannel(Channel channel) {
        return proxyChannels.contains(channel);
    }

    public static boolean removeProxyChannels(Channel proxyChannel) {
        proxyChannels.remove(proxyChannel);
        return true;
    }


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
        if (!proxyChannels.isEmpty()) {
            proxyChannels.close(channel -> channel.id().asLongText().equals(channelId));
        }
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

    public static boolean removeInActiveChannels(String proxyChannleId, String serverPort) {
        if (proxyClients.containsKey(proxyChannleId)) {
            ChannelGroup channels = proxyClients.get(proxyChannleId);
            Iterator<Channel> iterator = channels.iterator();
            while (iterator.hasNext()) {
                Channel next = iterator.next();
                InetSocketAddress serverAddress = (InetSocketAddress) next.localAddress();
                int port = serverAddress.getPort();
                if (serverPort.equals(port + "")) {
                    next.close();
                    break;
                }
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
