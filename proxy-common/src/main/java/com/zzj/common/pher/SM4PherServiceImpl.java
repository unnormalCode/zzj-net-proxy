package com.zzj.common.pher;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.Security;

public class SM4PherServiceImpl implements MsgPherService {

    static {
        // 注册 BouncyCastle
        Security.addProvider(new BouncyCastleProvider());
    }

    public static final String SM4 = "SM4";
    // 加密算法/分组加密模式/分组填充方式
    // PKCS5Padding-以8个字节为一组进行分组加密
    // 定义分组加密模式使用：PKCS5Padding
    public static final String PADDING = "SM4/ECB/PKCS5Padding";
    // 128-32位16进制；256-64位16进制
    public static final int DEFAULT_KEY_SIZE = 128;

    // 密钥，长度16位，可以用26个字母和数字组成
    private String key = ":$oo0>2jWvU<@FkN";

    @Override
    public byte[] encodeByteArray(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance(PADDING, BouncyCastleProvider.PROVIDER_NAME);
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), SM4));
        byte[] encrypted = cipher.doFinal(data);
        return parseByte2HexStr(encrypted);
    }

    @Override
    public byte[] decodeByteArray(byte[] data) throws Exception {
        byte[] decodeData = parseHexStr2Byte(data);
        Cipher cipher = Cipher.getInstance(PADDING, BouncyCastleProvider.PROVIDER_NAME);
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), SM4));
        return cipher.doFinal(decodeData);
    }

    /**
     * 将二进制转换成十六进制（Hex）
     */
    private static byte[] parseByte2HexStr(byte[] buf) {
        StringBuilder sb = new StringBuilder();
        for (byte b : buf) {
            String hex = Integer.toHexString(b & 0xFF);
            if (hex.length() == 1) {
                hex = '0' + hex;
            }
            sb.append(hex.toUpperCase());
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 将十六进制（Hex）转换成二进制
     */
    private static byte[] parseHexStr2Byte(byte[] buf) {
        String hexStr = new String(buf);
        if (hexStr.length() < 1) {
            return null;
        } else {
            int half = hexStr.length() / 2;
            byte[] result = new byte[half];
            for (int i = 0; i < half; i++) {
                int high = Integer.parseInt(hexStr.substring(i * 2, i * 2 + 1), 16);
                int low = Integer.parseInt(hexStr.substring(i * 2 + 1, i * 2 + 2), 16);
                result[i] = (byte) (high * 16 + low);
            }
            return result;
        }
    }

}
