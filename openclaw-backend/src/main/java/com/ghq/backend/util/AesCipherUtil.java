package com.ghq.backend.util;

import com.ghq.backend.exception.BusinessException;
import org.apache.commons.codec.binary.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * AES 加解密工具。
 */
@Component
public class AesCipherUtil {

    @Value("${backend.security.aes-key}")
    private String aesKey;

    private SecretKeySpec secretKeySpec;

    /**
     * 初始化密钥。
     */
    @PostConstruct
    public void init() {
        byte[] keyBytes = Arrays.copyOf(aesKey.getBytes(StandardCharsets.UTF_8), 16);
        this.secretKeySpec = new SecretKeySpec(keyBytes, "AES");
    }

    /**
     * 加密文本。
     *
     * @param plainText 明文
     * @return 密文
     */
    public String encrypt(String plainText) {
        return doCipher(plainText, Cipher.ENCRYPT_MODE);
    }

    /**
     * 解密文本。
     *
     * @param cipherText 密文
     * @return 明文
     */
    public String decrypt(String cipherText) {
        return doCipher(cipherText, Cipher.DECRYPT_MODE);
    }

    private String doCipher(String content, int mode) {
        try {
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(mode, secretKeySpec);
            if (mode == Cipher.ENCRYPT_MODE) {
                return Base64.encodeBase64String(cipher.doFinal(content.getBytes(StandardCharsets.UTF_8)));
            }
            byte[] decoded = Base64.decodeBase64(content);
            return new String(cipher.doFinal(decoded), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new BusinessException(500, "敏感信息处理失败");
        }
    }
}
