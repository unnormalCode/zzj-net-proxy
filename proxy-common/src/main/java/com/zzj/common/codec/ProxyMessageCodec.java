package com.zzj.common.codec;

import com.alibaba.fastjson.JSON;
import com.zzj.common.contants.ProxyContants;
import com.zzj.common.entity.ProxyMessage;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageCodec;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
public class ProxyMessageCodec extends ByteToMessageCodec<ProxyMessage> {

    @Override
    protected void encode(ChannelHandlerContext ctx, ProxyMessage msg, ByteBuf out) throws Exception {
        out.writeBytes(ProxyContants.MAGIC_NUM);
        out.writeByte(ProxyContants.PRO_VERSION);
        out.writeByte(msg.getMessageType());
        byte[] jsonBytes = JSON.toJSONBytes(msg);
        out.writeInt(jsonBytes.length);
        out.writeBytes(jsonBytes);
    }

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) throws Exception {
        short magicNum = in.readShort();
        byte proVersion = in.readByte();
        byte messageType = in.readByte();
        int bodyLength = in.readInt();
        byte[] bodyBytes = new byte[bodyLength];
        in.readBytes(bodyBytes);
        ProxyMessage response = JSON.parseObject(bodyBytes, ProxyMessage.class);
        out.add(response);
    }
}
