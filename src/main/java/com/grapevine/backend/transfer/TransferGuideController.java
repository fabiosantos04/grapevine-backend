package com.grapevine.backend.transfer;

import com.grapevine.backend.transfer.dto.CreateTransferGuideRequest;
import com.grapevine.backend.transfer.dto.IncidentRequest;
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

    @GetMapping("/{id}")
    public TransferGuideResponse findById(@PathVariable Long id) {
        return transferGuideService.findById(id);
    }

    @PostMapping
    public TransferGuideResponse create(@RequestBody CreateTransferGuideRequest request) {
        return transferGuideService.create(request);
    }

    @PatchMapping("/{id}/prepare")
    public TransferGuideResponse prepare(@PathVariable Long id) {
        return transferGuideService.prepare(id);
    }

    @PatchMapping("/{id}/dispatch")
    public TransferGuideResponse dispatch(@PathVariable Long id) {
        return transferGuideService.dispatch(id);
    }

    @PatchMapping("/{id}/deliver")
    public TransferGuideResponse deliver(@PathVariable Long id) {
        return transferGuideService.deliver(id);
    }

    @PatchMapping("/{id}/incident")
    public TransferGuideResponse reportIncident(@PathVariable Long id,
                                                @RequestBody IncidentRequest request) {
        return transferGuideService.reportIncident(id, request);
    }

    @PatchMapping("/{id}/resume")
    public TransferGuideResponse resume(@PathVariable Long id) {
        return transferGuideService.resume(id);
    }

    @PatchMapping("/{id}/cancel")
    public TransferGuideResponse cancel(@PathVariable Long id) {
        return transferGuideService.cancel(id);
    }
}