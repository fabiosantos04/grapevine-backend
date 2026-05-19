package com.grapevine.backend.transfer.dto;

import com.grapevine.backend.transfer.TransferType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class TransferGuideResponse {

    private Long id;
    private TransferType type;
    private String originWarehouse;
    private String destinationWarehouse;
    private String description;
    private String createdBy;
    private LocalDateTime createdAt;
    private List<TransferGuideItemResponse> items;
}