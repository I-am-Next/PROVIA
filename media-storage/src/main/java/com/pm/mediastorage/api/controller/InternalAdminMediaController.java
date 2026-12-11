package com.pm.mediastorage.api.controller;

import com.pm.mediastorage.application.model.MediaContentResult;
import com.pm.mediastorage.application.service.AdminVerificationDocumentService;
import com.pm.mediastorage.domain.port.out.StorageContent;
import com.pm.mediastorage.exception.MediaAccessDeniedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/internal/admin/media")
public class InternalAdminMediaController {

    private static final String INTERNAL_SECRET_HEADER =
            "X-Internal-Service-Key";

    private final AdminVerificationDocumentService documentService;
    private final String internalSecret;

    public InternalAdminMediaController(
            AdminVerificationDocumentService documentService,
            @Value("${media.admin.internal-secret}") String internalSecret
    ) {
        this.documentService = documentService;
        this.internalSecret = internalSecret;
    }

    @GetMapping("/{mediaId}/content")
    public ResponseEntity<Resource> getVerificationDocument(
            @PathVariable String mediaId,
            @RequestHeader(
                    value = INTERNAL_SECRET_HEADER,
                    required = false
            ) String suppliedSecret
    ) {
        validateInternalSecret(suppliedSecret);

        MediaContentResult result =
                documentService.getVerificationDocument(mediaId);

        StorageContent content = result.storageContent();

        InputStreamResource resource =
                new InputStreamResource(content.content());

        String filename = result.mediaFile().originalFilename();

        ContentDisposition disposition =
                ContentDisposition.inline()
                        .filename(filename, StandardCharsets.UTF_8)
                        .build();

        return ResponseEntity.ok()
                .contentType(resolveMediaType(content.contentType()))
                .contentLength(content.contentLength())
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .header("X-Content-Type-Options", "nosniff")
                .body(resource);
    }

    private void validateInternalSecret(String suppliedSecret) {

        if (!StringUtils.hasText(internalSecret)) {
            throw new IllegalStateException(
                    "Media Service internal admin secret is not configured"
            );
        }

        if (!StringUtils.hasText(suppliedSecret)) {
            throw new MediaAccessDeniedException(
                    "Internal service authentication is required"
            );
        }

        boolean matches = MessageDigest.isEqual(
                internalSecret.getBytes(StandardCharsets.UTF_8),
                suppliedSecret.getBytes(StandardCharsets.UTF_8)
        );

        if (!matches) {
            throw new MediaAccessDeniedException(
                    "Internal service authentication failed"
            );
        }
    }

    private MediaType resolveMediaType(String contentType) {

        if (!StringUtils.hasText(contentType)) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }

        try {
            return MediaType.parseMediaType(contentType);
        } catch (IllegalArgumentException exception) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}