package com.grapevine.backend.transfer;

import com.grapevine.backend.transfer.dto.CreateTransferGuideRequest;
import com.grapevine.backend.transfer.dto.TransferGuideResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transfer-guides")
@RequiredArgsConstructor
public class TransferGuideController {

    private final TransferGuideService transferGuideService;

    @GetMapping
    public List<TransferGuideResponse> findAll() {
        return transferGuideService.findAll();
    }

    @PostMapping
    public TransferGuideResponse create(@RequestBody CreateTransferGuideRequest request) {
        return transferGuideService.create(request);
    }
}