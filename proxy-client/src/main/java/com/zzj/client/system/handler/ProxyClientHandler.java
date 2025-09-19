package com.zzj.client.system.handler;

import com.zzj.client.system.proxy.TcpClient;
import com.zzj.client.system.session.ActiveSession;
import com.zzj.common.contants.ProxyContants;
import com.zzj.common.entity.ProxyMessage;
import com.zzj.common.handler.CommonProxyHandler;
import com.zzj.common.pher.AESPherServiceImpl;
import com.zzj.common.pher.MsgPherService;
import com.zzj.common.pher.SM4PherServiceImpl;
import com.zzj.common.utils.PropertyUtils;
import io.netty.channel.*;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.bytes.ByteArrayDecoder;
import io.netty.handler.codec.bytes.ByteArrayEncoder;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * @author zhangzhijie
 * @date 20250904
 * 代理客户端处理器
 */
@Slf4j
public class ProxyClientHandler extends CommonProxyHandler {
    private String token;
    private String decodeType;
    private MsgPherService pherService;


    public ProxyClientHandler() {
    }

    public ProxyClientHandler(String serverTokenText, String decodeType) {
        this.token = serverTokenText;
        this.decodeType = decodeType;
        if ("AES".equals(decodeType)) {
            pherService = new AESPherServiceImpl();
        } else if ("SM4".equals(decodeType)) {
            pherService = new SM4PherServiceImpl();
        }
    }

    TcpClient localClient = new TcpClient();

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        ProxyMessage registerMsg = new ProxyMessage();
        registerMsg.setMessageType(ProxyContants.MESSAGE_TYPE_REGISTER);
        //registerMsg.setToken(PropertyUtils.getProperty("server.token"));
        //registerMsg.setConnectMessage(PropertyUtils.getProperty("server.remote.port"));
        registerMsg.setToken(token);
        registerMsg.setDecodeType(decodeType);
        ctx.writeAndFlush(registerMsg);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        super.exceptionCaught(ctx, cause);
    }


    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        log.info("disconnect from server");
        ctx.close();
    }


    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        ProxyMessage proxyMessage = (ProxyMessage) msg;
        byte messageType = proxyMessage.getMessageType();
        if (ProxyContants.MESSAGE_TYPE_REGISTER_RESPONSE == messageType) {
            if (!proxyMessage.isRequestSuccess()) {
                log.warn("connect to server error : {}", proxyMessage.getErrorMessage());
                ctx.close();
            } else {
                ActiveSession.toServerChannel = ctx.channel();
                log.info("connect to server success");
            }
        } else if (ProxyContants.MESSAGE_TYPE_CONNECT_RESPONSE == messageType) {
            updateConnectStatus(ctx, proxyMessage);
        } else if (ProxyContants.MESSAGE_TYPE_DISCONNECT == messageType) {
            String requestChannelId = proxyMessage.getRequestChannelId();
            ActiveSession.removeRequestChannel(requestChannelId);
        } else if (ProxyContants.MESSAGE_TYPE_PROXY_DATA == messageType) {
            ActiveSession.writeAndFlush(proxyMessage);
        } else if (ProxyContants.MESSAGE_TYPE_CONNECT == messageType) {
            createLocalClient(ctx, proxyMessage);
        }
    }

    private void createLocalClient(ChannelHandlerContext ctx, ProxyMessage proxyMessage) {
        String localPort = proxyMessage.getConnectMessage();
        Channel localChannel = localClient.startClient(ProxyContants.CLIENT_REMOTE_NAME, PropertyUtils.getProperty("proxy.target.address"),
                Integer.valueOf(localPort), new ChannelInitializer<SocketChannel>() {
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
                log.info("request channel closed,disconnect remote channel {} ", proxyMessage.getRequestChannelId());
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

    private void updateConnectStatus(ChannelHandlerContext ctx, ProxyMessage proxyMessage) {
        String connectMessage = proxyMessage.getConnectMessage();
        boolean requestSuccess = proxyMessage.isRequestSuccess();
        if (!requestSuccess) {
            String errorMessage = proxyMessage.getErrorMessage();
            ActiveSession.connectStatusMap.put(connectMessage,errorMessage);
            log.info("创建代理通道失败，错误信息 {}", errorMessage);
            return;
        }
        ActiveSession.connectStatusMap.put(connectMessage,"success");
    }

    private void disconnectChannel(Channel channel, ProxyMessage proxyMessage) {
        String requestChannelId = proxyMessage.getRequestChannelId();
        ProxyMessage disconnectMsg = new ProxyMessage();
        disconnectMsg.setMessageType(ProxyContants.MESSAGE_TYPE_DISCONNECT);
        disconnectMsg.setRequestChannelId(requestChannelId);
        channel.writeAndFlush(disconnectMsg);
        ActiveSession.removeRequestChannel(requestChannelId);
    }
}
