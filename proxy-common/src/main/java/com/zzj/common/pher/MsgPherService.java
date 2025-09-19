package com.zzj.common.pher;

public interface MsgPherService {

    /**
     * 加密
     * @param data
     * @return
     */
    byte[] encodeByteArray(byte[] data) throws Exception;

    /**
     * 解密
     * @param data
     * @return
     */
    byte[] decodeByteArray(byte[] data) throws Exception;
}
