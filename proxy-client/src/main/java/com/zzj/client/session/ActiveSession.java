package com.zzj.client.session;

import com.zzj.common.entity.ProxyMessage;
import io.netty.channel.Channel;
import lombok.extern.slf4j.Slf4j;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author zhangzhijie
 * @date 20250904
 * 通信session管理器
 */
@Slf4j
public class ActiveSession {

    /**
     * 远程请求创建的客户端连接通道
     */
    private static ConcurrentHashMap<String, Channel> remoteChannelMap = new ConcurrentHashMap(32);


    public static void addRequestChannel(Channel channel, String requestChannelId) {
        remoteChannelMap.put(requestChannelId, channel);
    }

    public static void removeRequestChannel(String requestChannelId) {
        Channel remove = remoteChannelMap.remove(requestChannelId);
        //remove.close();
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
        if(remoteChannelMap.containsKey(requestChannelId)) {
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
