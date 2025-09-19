package com.zzj.server.http.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class ResponseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 客户端地址
     */
    private String clientAddress;

    private String clientChannelId;

    private Integer activeChannelCount;
    /**
     * 本地代理端口
     */
    private Integer proxyPort;

    private String proxyChannelId;
}
