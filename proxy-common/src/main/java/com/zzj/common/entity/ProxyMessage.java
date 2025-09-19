package com.zzj.common.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProxyMessage implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
     * 请求类型
     */
    private byte messageType;
    /**
     * 代理服务器和代理客户端之间的消息体
     */
    private String connectMessage;
    /**
     * 异常信息
     */
    private String errorMessage;
    /**
     * 代理源端的消息体
     */
    private byte[] remoteMessage;
    /**
     * 通道id，支持多客户端访问代理端口
     */
    private String requestChannelId;
    /**
     * 请求token，校验请求是否合法
     */
    private String token;
    /**
     * 加密方式
     */
    private String decodeType;

    private boolean requestSuccess;
}
