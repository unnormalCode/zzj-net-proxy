package com.zzj.common.contants;

public class ProxyContants {
    /**
     * 负责转发请求的服务端
     */
    public static final String SERVER_PROXY_NAME = "proxy_server";
    public static final String SERVER_HTTP_NAME = "http_server";

    /**
     * 负责接收用户侧请求的服务端
     */
    public static final String SERVER_REMOTE_NAME = "remote_server";
    /**
     * 负责转发请求的客户端
     */
    public static final String CLIENT_PROXY_NAME = "proxy_client";
    /**
     * 负责请求本地服务的客户端
     */
    public static final String CLIENT_REMOTE_NAME = "remote_client";
    /**
     * token
     */
    public static  final String token = ":$oo0>2jWvU<@FkN";

    /**
     * 头部魔数
     */
    public static  final byte[] MAGIC_NUM = new byte[]{9, 6};
    /**
     * 协议版本
     */
    public static  final byte PRO_VERSION = 1;

    /**
     * 心跳检测
     */
    public static final byte MESSAGE_TYPE_HEARTBEAT = 0;
    /**
     * 注册代理连接
     */
    public static final byte MESSAGE_TYPE_CONNECT= 1;
    public static final byte MESSAGE_TYPE_CONNECT_RESPONSE= 2;
    /**
     * 断开代理连接
     */
    public static final byte MESSAGE_TYPE_DISCONNECT = 3;
    public static final byte MESSAGE_TYPE_DISCONNECT_RESPONSE = 4;
    /**
     * 发起调用
     */
    public static final byte MESSAGE_TYPE_PROXY_DATA = 5;
    public static final byte MESSAGE_TYPE_PROXY_DATA_RESPONSE = 6;

    public static final byte MESSAGE_TYPE_REGISTER= 7;
    public static final byte MESSAGE_TYPE_REGISTER_RESPONSE= 8;
}
