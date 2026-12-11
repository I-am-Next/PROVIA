package com.pm.providerservice.client;

import com.pm.providerservice.client.dto.MediaValidationApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(
        name = "media-storage-service",
        contextId = "mediaPortfolioClient",
        url = "${services.media.url}"
)
public interface MediaValidationClient {

    @GetMapping("/api/v1/media/{mediaId}/validate")
    MediaValidationApiResponse validateMedia(
            @PathVariable("mediaId") String mediaId,
            @RequestParam("expectedType") String expectedType,
            @RequestParam("expectedVisibility") String expectedVisibility,
            @RequestHeader("Authorization") String authorization
    );
}