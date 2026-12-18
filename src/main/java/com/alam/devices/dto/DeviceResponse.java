package com.alam.devices.dto;

import com.alam.devices.model.DeviceState;

import java.time.Instant;

public record DeviceResponse(
        Long id,
        String name,
        String brand,
        DeviceState state,
        Instant creationTime
) {
}
