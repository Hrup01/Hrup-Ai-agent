package com.hrup.hrupaiagent.storage;

import com.hrup.hrupaiagent.comment.constant.FileConstant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

@Service
public class LocalObjectStorageService implements ObjectStorageService {

    private final String publicBaseUrl;
    private final int serverPort;
    private final String contextPath;

    public LocalObjectStorageService(
            @Value("${app.object-storage.public-base-url:}") String publicBaseUrl,
            @Value("${server.port:8080}") int serverPort,
            @Value("${server.servlet.context-path:}") String contextPath) {
        this.publicBaseUrl = publicBaseUrl;
        this.serverPort = serverPort;
        this.contextPath = contextPath;
    }

    @Override
    public String upload(Path localFile, String objectName) throws IOException {
        String normalizedObjectName = normalizeObjectName(objectName);
        Path uploadRoot = Path.of(FileConstant.FILE_UPLOAD_PATH).toAbsolutePath().normalize();
        Path targetPath = uploadRoot.resolve(normalizedObjectName).normalize();
        if (!targetPath.startsWith(uploadRoot)) {
            throw new IOException("Invalid object name: " + objectName);
        }
        Files.createDirectories(targetPath.getParent());
        Path sourcePath = localFile.toAbsolutePath().normalize();
        if (!sourcePath.equals(targetPath)) {
            Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }
        return buildFileUrl(normalizedObjectName);
    }

    private String buildFileUrl(String objectName) {
        String encodedObjectName = encodeObjectName(objectName);
        if (StringUtils.hasText(publicBaseUrl)) {
            return trimTrailingSlash(publicBaseUrl) + "/files/" + encodedObjectName;
        }

        try {
            return ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/files/")
                    .path(encodedObjectName)
                    .toUriString();
        } catch (IllegalStateException ignored) {
            return "http://localhost:" + serverPort + normalizeContextPath(contextPath) + "/files/" + encodedObjectName;
        }
    }

    private String normalizeObjectName(String objectName) {
        String candidate = objectName.replace("\\", "/").replaceAll("^/+", "");
        Path normalizedPath = Path.of(candidate).normalize();
        List<String> parts = new ArrayList<>();
        for (Path part : normalizedPath) {
            parts.add(part.toString());
        }
        return String.join("/", parts);
    }

    private String encodeObjectName(String objectName) {
        return URLEncoder.encode(objectName, StandardCharsets.UTF_8).replace("+", "%20").replace("%2F", "/");
    }

    private String trimTrailingSlash(String value) {
        return value.replaceAll("/+$", "");
    }

    private String normalizeContextPath(String value) {
        if (!StringUtils.hasText(value) || "/".equals(value)) {
            return "";
        }
        return value.startsWith("/") ? value : "/" + value;
    }
}
