package com.zzj.common.utils;


import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.util.encoders.Hex;

import javax.crypto.KeyGenerator;
import java.security.SecureRandom;
import java.security.Security;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 随机字符串生成工具类
 * 生成包含大小写字母、数字和特殊符号的混合字符串
 */
public class RandomStringGeneratorUtils {
    // 定义字符集
    private static final String LOWERCASE = "abcdefghijklmnopqrstuvwxyz";
    private static final String UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String DIGITS = "0123456789";
    private static final String SPECIAL_CHARS = "!@#$%^&*()-_=+[]{}|;:,.<>?";

    // 合并所有字符集
    private static final String ALL_CHARS = LOWERCASE + UPPERCASE + DIGITS + SPECIAL_CHARS;

    // 使用安全随机数生成器
    private static final SecureRandom random = new SecureRandom();

    /**
     * 生成指定长度的随机字符串
     * @param length 字符串长度
     * @return 包含四类字符的随机字符串
     */
    public static String generate(int length) {
        if (length < 4) {
            throw new IllegalArgumentException("长度必须至少为4，以确保包含所有字符类型");
        }

        // 确保至少包含每类字符中的一个
        List<Character> password = new ArrayList<>();

        // 添加至少一个小写字母
        password.add(LOWERCASE.charAt(random.nextInt(LOWERCASE.length())));

        // 添加至少一个大写字母
        password.add(UPPERCASE.charAt(random.nextInt(UPPERCASE.length())));

        // 添加至少一个数字
        password.add(DIGITS.charAt(random.nextInt(DIGITS.length())));

        // 添加至少一个特殊字符
        password.add(SPECIAL_CHARS.charAt(random.nextInt(SPECIAL_CHARS.length())));

        // 填充剩余位置
        for (int i = 4; i < length; i++) {
            password.add(ALL_CHARS.charAt(random.nextInt(ALL_CHARS.length())));
        }

        // 打乱顺序
        Collections.shuffle(password, random);

        // 转换为字符串
        StringBuilder result = new StringBuilder(length);
        for (char c : password) {
            result.append(c);
        }

        return result.toString();
    }

    /**
     * 生成16位随机字符串
     * @return 16位随机字符串
     */
    public static String generate16() {
        return generate(16);
    }

    /**
     * 验证字符串是否包含所有要求的字符类型
     * @param str 要验证的字符串
     * @return 是否符合要求
     */
    public static boolean isValid(String str) {
        boolean hasLower = false;
        boolean hasUpper = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (char c : str.toCharArray()) {
            if (LOWERCASE.indexOf(c) != -1) hasLower = true;
            else if (UPPERCASE.indexOf(c) != -1) hasUpper = true;
            else if (DIGITS.indexOf(c) != -1) hasDigit = true;
            else if (SPECIAL_CHARS.indexOf(c) != -1) hasSpecial = true;

            if (hasLower && hasUpper && hasDigit && hasSpecial) {
                return true;
            }
        }

        return hasLower && hasUpper && hasDigit && hasSpecial;
    }

    // 测试方法
    public static void main(String[] args) throws Exception {
        // 生成10个示例并验证
        for (int i = 0; i < 10; i++) {
            String randomString = generate16();
            boolean valid = isValid(randomString);
            System.out.println("生成: " + randomString + " | 有效: " + valid + " | 长度: " + randomString.length());
        }
        System.out.println("SM4 生成密钥 "+generateKey("SM4"));
        System.out.println("AES 生成密钥 "+generateKey("AES"));
    }

    static {
        // 注册 BouncyCastle
        Security.addProvider(new BouncyCastleProvider());
    }
    public static final int DEFAULT_KEY_SIZE = 128;
    public static String generateKey(String algorithm) throws Exception {
        KeyGenerator kg = KeyGenerator.getInstance(algorithm, BouncyCastleProvider.PROVIDER_NAME);
        kg.init(DEFAULT_KEY_SIZE, new SecureRandom());
        return Hex.toHexString(kg.generateKey().getEncoded());
    }
}
