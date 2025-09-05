package com.zzj.common.codec;

import io.netty.handler.codec.LengthFieldBasedFrameDecoder;

/**
 * 长度帧解码器
 */
public class ProxyFrameDecoder extends LengthFieldBasedFrameDecoder {

    /**
     * 两个长度的魔数，一个长度的协议版本号，一个长度的消息类型
     * 四个长度的int类型消息长度
     * 8M的长度
     */
    public ProxyFrameDecoder() {
        this(Integer.MAX_VALUE, 4, 4, 0, 0);
    }

    public ProxyFrameDecoder(int maxFrameLength, int lengthFieldOffset, int lengthFieldLength, int lengthAdjustment, int initialBytesToStrip) {
        super(maxFrameLength, lengthFieldOffset, lengthFieldLength, lengthAdjustment, initialBytesToStrip);
    }
}
