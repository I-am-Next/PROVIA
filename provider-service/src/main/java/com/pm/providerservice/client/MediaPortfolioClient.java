package com.pm.providerservice.client;

import com.pm.providerservice.client.dto.ApiResponse;
import com.pm.providerservice.api.dto.MediaGalleryResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(
        name = "media-storage-service",
        url = "${services.media.url}"
)
public interface MediaPortfolioClient {

    @GetMapping("/api/v1/media/public/owners/{ownerId}/portfolio")
    ApiResponse<MediaGalleryResponse> getPublicPortfolio(
            @PathVariable("ownerId") String ownerId,
            @RequestParam("page") int page,
            @RequestParam("size") int size
    );
}
