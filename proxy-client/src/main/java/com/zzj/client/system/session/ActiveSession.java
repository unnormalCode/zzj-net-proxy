package com.zzj.client.system.session;

import com.zzj.common.entity.ProxyMessage;
import io.netty.channel.Channel;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author zhangzhijie
 * @date 20250904
 * 通信session管理器
 */
@Slf4j
public class ActiveSession {

    /**
     * 跟服务端连接的channel
     */
    public static Channel toServerChannel;
    /**
     * 远程请求创建的客户端连接通道
     * 远程channelId与本地代理channel对应
     */
    private static ConcurrentHashMap<String, Channel> remoteChannelMap = new ConcurrentHashMap(32);

    /**
     * 代理连接信息
     */
    public static ConcurrentHashMap<String, String> connectStatusMap = new ConcurrentHashMap(32);


    public static boolean serverChannelActive() {
        if (toServerChannel == null) {
            return false;
        }
        return toServerChannel.isActive();
    }

    public static void closeAllLocalChannel() {
        Iterator<Map.Entry<String, Channel>> iterator = remoteChannelMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Channel> entry = iterator.next();
            Channel value = entry.getValue();
            value.close();
            iterator.remove();
        }
        if (serverChannelActive()) {
            toServerChannel.close();
        }
    }


    public static void addRequestChannel(Channel localChannel, String requestChannelId) {
        remoteChannelMap.put(requestChannelId, localChannel);
    }

    public static void removeRequestChannel(String requestChannelId) {
        Channel remove = remoteChannelMap.remove(requestChannelId);
        //remove.close();
    }

    public static String removeLocalChannel(String localPort) {
        Iterator<Map.Entry<String, Channel>> iterator = remoteChannelMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Channel> entry = iterator.next();
            Channel localChannel = entry.getValue();
            InetSocketAddress localAddress = (InetSocketAddress) localChannel.remoteAddress();
            int port = localAddress.getPort();
            if (localPort.equals(port + "")) {
                iterator.remove();
                localChannel.close();
                return entry.getKey();
            }
        }
        return "";
    }

    public static void removeLocalChannel(Channel localChannel) {
        Iterator<Map.Entry<String, Channel>> iterator = remoteChannelMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Channel> entry = iterator.next();
            if (entry.getValue().id().asLongText().equals(localChannel.id().asLongText())) {
                iterator.remove();
                localChannel.close();
                break;
            }
        }
    }

    public static void writeAndFlush(ProxyMessage proxyMessage) {
        String requestChannelId = proxyMessage.getRequestChannelId();
        if (remoteChannelMap.containsKey(requestChannelId)) {
            remoteChannelMap.get(requestChannelId).writeAndFlush(proxyMessage.getRemoteMessage());
        }
    }

    public static String getRequestChannelId(String localChannleId) {
        String channelId = "";
        Iterator<Map.Entry<String, Channel>> iterator = remoteChannelMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Channel> entry = iterator.next();
            Channel localChannel = entry.getValue();
            if (localChannel != null) {
                if (localChannel.id().asLongText().equals(localChannleId)) {
                    channelId = entry.getKey();
                    if (!localChannel.isActive()) {
                        iterator.remove();
                    }
                    break;
                }
            }
        }
        return channelId;
    }
}
