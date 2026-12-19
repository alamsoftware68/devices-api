package com.alam.devices.controller;

import com.alam.devices.dto.DevicePatchRequest;
import com.alam.devices.dto.DeviceRequest;
import com.alam.devices.dto.DeviceResponse;
import com.alam.devices.model.DeviceState;
import com.alam.devices.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@Tag(name = "Devices", description = "Manage devices")
@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService){
        this.deviceService = deviceService;
    }

    @Operation(summary = "Create a new device")
    @ApiResponse(responseCode = "201", description = "Device created")
    @ApiResponse(responseCode = "400", description = "Invalid input")
    @PostMapping
    public ResponseEntity<DeviceResponse> create(@Valid @RequestBody DeviceRequest request){
        DeviceResponse created = deviceService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Get a device by id")
    @ApiResponse(responseCode = "200", description = "Device found")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @GetMapping("/{id}")
    public DeviceResponse getById(@PathVariable Long id){
        return deviceService.getById(id);
    }

    @Operation(summary = "List devices, optionally filtered by brand and/or state (paginated)")
    @GetMapping
    public Page<DeviceResponse> getDevices(
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) DeviceState state,
            @ParameterObject
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return deviceService.getDevices(brand, state, pageable);
    }

    @Operation(summary = "Fully update a device (name and brand cannot change while in use)")
    @ApiResponse(responseCode = "200", description = "Device updated")
    @ApiResponse(responseCode = "400", description = "Invalid input")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @ApiResponse(responseCode = "409", description = "Device is in use or was modified concurrently")
    @PutMapping("/{id}")
    public DeviceResponse update(@PathVariable Long id, @Valid @RequestBody DeviceRequest request) {
        return deviceService.update(id, request);
    }

    @Operation(summary = "Partially update a device (name and brand cannot change while in use)")
    @PatchMapping("/{id}")
    public DeviceResponse patch(@PathVariable Long id, @Valid @RequestBody DevicePatchRequest request) {
        return deviceService.patch(id, request);
    }

    @Operation(summary = "Delete a device (devices in use cannot be deleted)")
    @ApiResponse(responseCode = "204", description = "Device deleted")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @ApiResponse(responseCode = "409", description = "Device is in use")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        deviceService.delete(id);
    }
}
