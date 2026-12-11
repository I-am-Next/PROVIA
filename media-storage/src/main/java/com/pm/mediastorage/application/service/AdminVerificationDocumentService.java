package com.pm.mediastorage.application.service;

import com.pm.mediastorage.application.model.MediaContentResult;

public interface AdminVerificationDocumentService {

    MediaContentResult getVerificationDocument(String mediaId);
}