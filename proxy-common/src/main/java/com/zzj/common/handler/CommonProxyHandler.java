package com.zzj.common.handler;

import com.zzj.common.contants.ProxyContants;
import com.zzj.common.entity.ProxyMessage;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;

/**
 * 基础处理器
 */
@Slf4j
public class CommonProxyHandler extends ChannelInboundHandlerAdapter {

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("!Exception caught ...{} , error channel {}", cause.getMessage(),ctx);
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent e = (IdleStateEvent) evt;
            if (e.state() == IdleState.READER_IDLE) {
                log.warn("Read idle loss connection，channel  {}", ctx.channel());
                ctx.close();
            } else if (e.state() == IdleState.WRITER_IDLE) {
                ProxyMessage keepAliveMsg = new ProxyMessage();
                keepAliveMsg.setMessageType(ProxyContants.MESSAGE_TYPE_HEARTBEAT);
                ctx.writeAndFlush(keepAliveMsg);
            }
        }
    }
}
