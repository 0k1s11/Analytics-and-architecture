package com.repaircontrol.service;

import com.repaircontrol.config.FileStorageProperties;
import com.repaircontrol.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Set<String> ALLOWED_PHOTO_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_VIDEO_EXT = Set.of("mp4", "webm");

    private final FileStorageProperties properties;

    public FileStorageService(FileStorageProperties properties) {
        this.properties = properties;
    }

    public StoredFile storePhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("VALIDATION_ERROR", "Файл не передан", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > properties.getMaxPhotoBytes()) {
            throw new ApiException("FILE_TOO_LARGE", "Фото больше 10 МБ", HttpStatus.PAYLOAD_TOO_LARGE);
        }

        String originalName = file.getOriginalFilename() == null ? "photo" : file.getOriginalFilename();
        String ext = extension(originalName);
        if (!ALLOWED_PHOTO_EXT.contains(ext)) {
            throw new ApiException("UNSUPPORTED_MEDIA_TYPE", "Допустимы только JPG, PNG, WebP", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }

        String mime = detectPhotoMime(file);
        return store(file, originalName, ext, mime);
    }

    public StoredFile storeVideo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("VALIDATION_ERROR", "Видео не передано", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > properties.getMaxVideoBytes()) {
            throw new ApiException("FILE_TOO_LARGE", "Видео больше 50 МБ", HttpStatus.PAYLOAD_TOO_LARGE);
        }

        String originalName = file.getOriginalFilename() == null ? "video" : file.getOriginalFilename();
        String ext = extension(originalName);
        if (!ALLOWED_VIDEO_EXT.contains(ext)) {
            throw new ApiException("UNSUPPORTED_MEDIA_TYPE", "Допустимы только MP4 и WebM", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }

        String mime = detectVideoMime(file, ext);
        return store(file, originalName, ext, mime);
    }

    public Path resolveStored(String filePath) {
        return Path.of(filePath);
    }

    private StoredFile store(MultipartFile file, String originalName, String ext, String mime) {
        String storedName = UUID.randomUUID() + "." + ext;
        Path dir = Path.of(properties.getStoragePath()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(storedName);
            file.transferTo(target);
            return new StoredFile(originalName, target.toString(), mime, file.getSize());
        } catch (IOException ex) {
            throw new ApiException("INTERNAL_ERROR", "Не удалось сохранить файл", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private String detectPhotoMime(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(12);
            if (isJpeg(header)) {
                return "image/jpeg";
            }
            if (isPng(header)) {
                return "image/png";
            }
            if (isWebp(header)) {
                return "image/webp";
            }
        } catch (IOException ex) {
            throw new ApiException("UNSUPPORTED_MEDIA_TYPE", "Не удалось прочитать файл", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        throw new ApiException("UNSUPPORTED_MEDIA_TYPE", "Файл не является допустимым изображением", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    private String detectVideoMime(MultipartFile file, String ext) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(12);
            if ("webm".equals(ext) && isWebm(header)) {
                return "video/webm";
            }
            if ("mp4".equals(ext) && isMp4(header)) {
                return "video/mp4";
            }
        } catch (IOException ex) {
            throw new ApiException("UNSUPPORTED_MEDIA_TYPE", "Не удалось прочитать видео", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        throw new ApiException("UNSUPPORTED_MEDIA_TYPE", "Файл не является допустимым видео", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    private static boolean isJpeg(byte[] header) {
        return header.length >= 3 && header[0] == (byte) 0xFF && header[1] == (byte) 0xD8 && header[2] == (byte) 0xFF;
    }

    private static boolean isPng(byte[] header) {
        return header.length >= 8
                && header[0] == (byte) 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47
                && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A;
    }

    private static boolean isWebp(byte[] header) {
        if (header.length < 12) {
            return false;
        }
        String riff = new String(header, 0, 4);
        String webp = new String(header, 8, 4);
        return "RIFF".equals(riff) && "WEBP".equals(webp);
    }

    private static boolean isWebm(byte[] header) {
        return header.length >= 4
                && header[0] == 0x1A
                && header[1] == 0x45
                && header[2] == (byte) 0xDF
                && header[3] == (byte) 0xA3;
    }

    private static boolean isMp4(byte[] header) {
        if (header.length < 8) {
            return false;
        }
        // ISO BMFF: bytes 4..7 often "ftyp"
        return header[4] == 'f' && header[5] == 't' && header[6] == 'y' && header[7] == 'p';
    }

    private static String extension(String name) {
        int idx = name.lastIndexOf('.');
        if (idx < 0) {
            return "";
        }
        return name.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    public record StoredFile(String originalName, String path, String mimeType, long size) {
    }
}
