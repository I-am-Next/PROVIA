package com.pm.bookingservice.infrastructure.client;

import com.pm.bookingservice.integration.dto.CustomerSummaryBatchRequest;
import com.pm.bookingservice.integration.dto.CustomerSummaryResponse;
import com.pm.bookingservicefeign.userservice.UserServiceFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(
        name = "user-service",
        url = "${user-service.url}",
        configuration = UserServiceFeignConfig.class
)
public interface UserServiceClient {

    @PostMapping("/internal/users/customer-summaries")
    List<CustomerSummaryResponse> getCustomerSummaries(
            @RequestBody CustomerSummaryBatchRequest request
    );
}