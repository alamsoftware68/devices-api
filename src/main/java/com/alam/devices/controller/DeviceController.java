package com.alam.devices.controller;

import com.alam.devices.dto.DevicePatchRequest;
import com.alam.devices.dto.DeviceRequest;
import com.alam.devices.dto.DeviceResponse;
import com.alam.devices.model.DeviceState;
import com.alam.devices.service.DeviceService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService){
        this.deviceService = deviceService;
    }

    @PostMapping
    public ResponseEntity<DeviceResponse> ceate(@Valid @RequestBody DeviceRequest request){
        DeviceResponse created = deviceService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    public DeviceResponse getById(@PathVariable Long id){
        return deviceService.getById(id);
    }

    @GetMapping
    public Page<DeviceResponse> getDevices(
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) DeviceState state,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return deviceService.getDevices(brand, state, pageable);
    }

    @PutMapping("/{id}")
    public DeviceResponse update(@PathVariable Long id, @Valid @RequestBody DeviceRequest request) {
        return deviceService.update(id, request);
    }

    @PatchMapping("/{id}")
    public DeviceResponse patch(@PathVariable Long id, @Valid @RequestBody DevicePatchRequest request) {
        return deviceService.patch(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        deviceService.delete(id);
    }
}
