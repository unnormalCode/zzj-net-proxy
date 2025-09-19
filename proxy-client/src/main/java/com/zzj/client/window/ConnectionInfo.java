package com.zzj.client.window;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 连接信息，省去重新打开客户端时再输一边配置信息
 * @author zhangzhijie
 * @date 20250911
 */
@Data
@NoArgsConstructor
public class ConnectionInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 服务器地址
     */
    private String serverAddress;
    /**
     * 服务器端口
     */
    private String serverPort;
    /**
     * 密码
     */
    private String serverToken;
    /**
     * 加密方式
     */
    private String decodeType;
    /**
     * 远程代理地址1
     */
    private String remotePort1;
    /**
     * 本地代理地址1
     */
    private String localPort1;
    /**
     * 远程代理地址2
     */
    private String remotePort2;
    /**
     * 本地代理地址2
     */
    private String localPort2;
    /**
     * 远程代理地址3
     */
    private String remotePort3;
    /**
     * 本地代理地址3
     */
    private String localPort3;
}
