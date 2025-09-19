package com.zzj.server.http.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class RequestEntity implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
     * 认证口令
     */
    private String token;
    /**
     * 请求时间戳，校验请求是否有效
     */
    private String requestTimeStamp;
    /**
     * 连接的客户端通道id
     */
    private String clientChannelId;
    /**
     * 连接的代理请求通道id
     */
    private String proxyChannelId;
    /**
     * 执行命令 1-断开 2-断开并加入ip黑名单
     */
    private String commond;
}
