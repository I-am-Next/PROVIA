package com.pm.mediastorage.api.dto.response;

import com.pm.mediastorage.domain.model.MediaFile;
import com.pm.mediastorage.domain.model.MediaType;
import com.pm.mediastorage.domain.model.MediaVisibility;

public record MediaValidationResponse(

        String mediaId,

        MediaType mediaType,

        MediaVisibility visibility,

        boolean valid

) {

    public static MediaValidationResponse from(
            MediaFile mediaFile
    ) {

        return new MediaValidationResponse(
                mediaFile.id(),
                mediaFile.mediaType(),
                mediaFile.visibility(),
                true
        );
    }
}