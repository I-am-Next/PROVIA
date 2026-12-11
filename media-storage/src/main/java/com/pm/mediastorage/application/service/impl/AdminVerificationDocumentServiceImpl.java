package com.pm.mediastorage.application.service.impl;

import com.pm.mediastorage.application.model.MediaContentResult;
import com.pm.mediastorage.application.service.AdminVerificationDocumentService;
import com.pm.mediastorage.domain.model.MediaFile;
import com.pm.mediastorage.domain.model.MediaType;
import com.pm.mediastorage.domain.model.MediaVisibility;
import com.pm.mediastorage.domain.port.out.MediaMetadataPort;
import com.pm.mediastorage.domain.port.out.StorageContent;
import com.pm.mediastorage.domain.port.out.StoragePort;
import com.pm.mediastorage.exception.MediaAccessDeniedException;
import com.pm.mediastorage.exception.MediaNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AdminVerificationDocumentServiceImpl
        implements AdminVerificationDocumentService {

    private final MediaMetadataPort mediaMetadataPort;
    private final StoragePort storagePort;

    public AdminVerificationDocumentServiceImpl(
            MediaMetadataPort mediaMetadataPort,
            StoragePort storagePort
    ) {
        this.mediaMetadataPort = mediaMetadataPort;
        this.storagePort = storagePort;
    }

    @Override
    public MediaContentResult getVerificationDocument(String mediaId) {

        if (mediaId == null || mediaId.isBlank()) {
            throw new MediaNotFoundException("Media not found");
        }

        MediaFile mediaFile = mediaMetadataPort.findById(mediaId)
                .orElseThrow(() ->
                        new MediaNotFoundException("Media not found")
                );

        if (mediaFile.mediaType() != MediaType.DOCUMENT
                || mediaFile.visibility() != MediaVisibility.PRIVATE) {
            throw new MediaAccessDeniedException(
                    "Only private documents can be retrieved through this endpoint"
            );
        }

        StorageContent storageContent =
                storagePort.retrieve(mediaFile.objectKey());

        return new MediaContentResult(mediaFile, storageContent);
    }
}