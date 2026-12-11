package com.pm.mediastorage.domain.port.in;

import com.pm.mediastorage.application.model.MediaContentResult;
import com.pm.mediastorage.application.model.MediaDeliveryResult;
import com.pm.mediastorage.domain.model.MediaPage;
import com.pm.mediastorage.domain.model.MediaType;
import com.pm.mediastorage.domain.model.MediaVisibility;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface MediaStorageUseCase {

    MediaDeliveryResult uploadProfilePhoto(
            MultipartFile file
    );

    MediaDeliveryResult uploadPortfolioImage(
            MultipartFile file
    );

    MediaDeliveryResult uploadDocument(
            MultipartFile file
    );

    MediaDeliveryResult getMedia(
            String mediaId
    );

    MediaContentResult getMediaContent(
            String mediaId
    );

    MediaPage getPublicPortfolio(
            String ownerId,
            int page,
            int size
    );

    void deleteMedia(
            String mediaId
    );

    void validateMedia(
            String mediaId,
            MediaType expectedType,
            MediaVisibility expectedVisibility
    );

    MediaDeliveryResult uploadBookingAttachment(
            MultipartFile file
    );

    MediaDeliveryResult uploadChatAttachment(
            MultipartFile file
    );

    MediaDeliveryResult getBookingMedia(
            String mediaId,
            UUID bookingId
    );

    MediaContentResult getBookingMediaContent(
            String mediaId,
            UUID bookingId
    );


}