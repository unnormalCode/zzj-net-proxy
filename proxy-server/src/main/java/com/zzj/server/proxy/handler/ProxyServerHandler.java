package com.zzj.server.proxy.handler;

import com.zzj.common.contants.ProxyContants;
import com.zzj.common.entity.ProxyMessage;
import com.zzj.common.handler.CommonProxyHandler;
import com.zzj.common.utils.PropertyUtils;
import com.zzj.server.proxy.TcpServer;
import com.zzj.server.proxy.session.ActiveSession;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.bytes.ByteArrayDecoder;
import io.netty.handler.codec.bytes.ByteArrayEncoder;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.Random;

/**
 * @author zhangzhijie
 * @date 20250904
 * 代理服务处理器
 */
@Slf4j
public class ProxyServerHandler extends CommonProxyHandler {

    private static StringBuffer sbf = new StringBuffer();
    private static final String TOKEN = PropertyUtils.getProperty("server.token");
    private static TcpServer baseServer = new TcpServer();


    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {

    }

    private String getRequestAddress(ChannelHandlerContext ctx) {
        InetSocketAddress socketAddress = (InetSocketAddress) ctx.channel().localAddress();
        String hostString = socketAddress.getHostString();
        int port = socketAddress.getPort();
        sbf.delete(0, sbf.length());
        return sbf.append(hostString).append(":").append(port).toString();
    }


    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        log.info("channel {} inactive，release", ctx.channel());
        ActiveSession.removeInActiveChannels(ctx.channel().id().asLongText());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        super.exceptionCaught(ctx, cause);
        log.info("channel {} got exception，release", ctx.channel());
        ActiveSession.removeInActiveChannels(ctx.channel().id().asLongText());
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        ProxyMessage requestMsg = (ProxyMessage) msg;
        byte messageType = requestMsg.getMessageType();
        if (ProxyContants.MESSAGE_TYPE_REGISTER == messageType) {
            processRegisterRequest(requestMsg, ctx);
        } else if (ProxyContants.MESSAGE_TYPE_CONNECT == messageType) {
            processConnectRequest(requestMsg, ctx);
        } else if (ProxyContants.MESSAGE_TYPE_DISCONNECT == messageType) {
            processDisconnectRequest(requestMsg, ctx);
        } else if (ProxyContants.MESSAGE_TYPE_PROXY_DATA_RESPONSE == messageType) {
            processResponseData(requestMsg,ctx);

        } else if (ProxyContants.MESSAGE_TYPE_HEARTBEAT == messageType) {
            //心跳检测不做处理
        } else {
            log.warn("invalid messageType,receive msg {}", msg);
        }
    }

    private void processResponseData(ProxyMessage requestMsg, ChannelHandlerContext ctx) {
        Channel proxyClientChannel = ctx.channel();
        if (!ActiveSession.validChannel(proxyClientChannel)) {
            log.info("channel invalid,close channel ---");
            ctx.close();
        }
        ActiveSession.writeAndFlush(requestMsg, ctx);
    }

    private void processRegisterRequest(ProxyMessage requestMsg, ChannelHandlerContext ctx) {
        Channel proxyClientChannel = ctx.channel();
        String token = requestMsg.getToken();
        if (!StringUtil.isNullOrEmpty(TOKEN) && !TOKEN.equals(token)) {
            log.warn("proxyClient  {} inValid token ,close channel", proxyClientChannel);
            ctx.close();
            return;
        }
        ActiveSession.addProxyChannels(ctx.channel(), requestMsg.getDecodeType());
        ProxyMessage responseMsg = new ProxyMessage();
        responseMsg.setMessageType(ProxyContants.MESSAGE_TYPE_REGISTER_RESPONSE);
        responseMsg.setRequestSuccess(true);
        proxyClientChannel.writeAndFlush(responseMsg);
    }

    private void processDisconnectRequest(ProxyMessage requestMsg, ChannelHandlerContext ctx) {
        Channel proxyClientChannel = ctx.channel();
        if (!ActiveSession.validChannel(proxyClientChannel)) {
            log.info("channel invalid,close channel ---");
            ctx.close();
        }
        String requestChannelId = requestMsg.getRequestChannelId();
        String connectMessage = requestMsg.getConnectMessage();
        if(!StringUtil.isNullOrEmpty(requestChannelId)) {
            ActiveSession.removeInActiveChannels(requestChannelId);
            log.info("got disconnect msg,release channelId {}", requestChannelId);
        } else {
            ActiveSession.removeInActiveChannels(ctx.channel().id().asLongText(),connectMessage);
            log.info("got disconnect msg,release port {}", connectMessage);
        }
    }

    /**
     * 代理客户端发起连接时调用
     *
     * @param requestMsg
     * @param ctx
     */
    private void processConnectRequest(ProxyMessage requestMsg, ChannelHandlerContext ctx) {
        Channel proxyClientChannel = ctx.channel();
        if (!ActiveSession.validChannel(proxyClientChannel)) {
            log.info("channel invalid,close channel ---");
            ctx.close();
        }
        ProxyMessage responseMsg = new ProxyMessage();
        responseMsg.setMessageType(ProxyContants.MESSAGE_TYPE_CONNECT_RESPONSE);
        try {
            String connectMessage = requestMsg.getConnectMessage();
            String[] remoteWithLocal = connectMessage.split(":");
            String remotePortText = remoteWithLocal[0];
            Integer remotePort = getRemotePort(remotePortText);
            Channel remoteChannel = baseServer.startServer(ProxyContants.SERVER_REMOTE_NAME, remotePort, new ChannelInitializer<SocketChannel>() {
                @Override
                protected void initChannel(SocketChannel ch) {
                    ChannelPipeline pipeline = ch.pipeline();
                    pipeline.addLast(new ByteArrayDecoder());
                    pipeline.addLast(new ByteArrayEncoder());
                    pipeline.addLast(new RemoteServerHandler(proxyClientChannel,remoteWithLocal[1]));
                }
            });
            ActiveSession.putActiveChannels(proxyClientChannel, remoteChannel);
            log.info("putActiveChannels {} : {}", proxyClientChannel, remoteChannel);
            String serverClientPort = remotePort + ":" + remoteWithLocal[1];
            responseMsg.setConnectMessage(serverClientPort);
            responseMsg.setRequestChannelId(remoteChannel.id().asLongText());
            responseMsg.setRequestSuccess(true);
        } catch (Exception e) {
            log.error("create remote server failed,error msg  {}", e.getMessage());
            responseMsg.setRequestSuccess(false);
            responseMsg.setErrorMessage(e.getMessage());
        }
        proxyClientChannel.writeAndFlush(responseMsg);
    }

    private synchronized int getRemotePort(String message) {
        int remotePort;
        try {
            remotePort = Integer.parseInt(message);
        } catch (Exception e) {
            remotePort = new Random().nextInt(1024, 65535);
        }
        try (ServerSocket ignored = new ServerSocket(remotePort)) {
            log.info("use port {}", remotePort);
        } catch (IOException e) {
            log.debug("port {} already used，find other port", remotePort);
            remotePort = new Random().nextInt(1024, 65535);
            remotePort = getRemotePort(remotePort + "");
        }
        return remotePort;
    }
}
