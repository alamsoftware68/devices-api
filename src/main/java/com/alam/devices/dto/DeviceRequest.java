package com.alam.devices.dto;

import com.alam.devices.model.DeviceState;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DeviceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 100) String brand,
        @NotNull DeviceState state
) {
}
