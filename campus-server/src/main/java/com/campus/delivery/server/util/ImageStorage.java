package com.campus.delivery.server.util;

import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.config.ServerConfig;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 商品图片本地存储：限制大小和扩展名，写入服务端 data/images 目录。
 * 返回绝对路径，单机演示时客户端可直接读取；打包或换机器时建议改为 HTTP 或协议传输。
 */
public final class ImageStorage {

    private static final long MAX_SIZE_BYTES = 2L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".gif");

    private ImageStorage() {
    }

    public static String save(String base64, String originalFileName) {
        if (base64 == null || base64.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "图片内容为空");
        }
        String pureBase64 = base64;
        int comma = pureBase64.indexOf(',');
        if (pureBase64.startsWith("data:") && comma > 0) {
            pureBase64 = pureBase64.substring(comma + 1);
        }
        String extension = extensionOf(originalFileName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "仅支持 png/jpg/jpeg/gif 图片");
        }
        byte[] bytes;
        try {
            bytes = Base64.getMimeDecoder().decode(pureBase64);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "图片内容不是合法的 Base64");
        }
        if (bytes.length == 0 || bytes.length > MAX_SIZE_BYTES) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "图片大小必须在 2MB 以内");
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "无法识别的图片格式");
            }
            Path dir = ServerConfig.imageDir();
            Files.createDirectories(dir);
            String fileName = UUID.randomUUID().toString().replace("-", "") + extension;
            Path target = dir.resolve(fileName);
            Files.write(target, bytes);
            return target.toString();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "保存商品图片失败: " + e.getMessage(), e);
        }
    }

    private static String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        return fileName.substring(dot).toLowerCase(Locale.ROOT);
    }
}
