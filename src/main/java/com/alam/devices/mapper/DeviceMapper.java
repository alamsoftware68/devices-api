package com.alam.devices.mapper;

import com.alam.devices.dto.DeviceRequest;
import com.alam.devices.dto.DeviceResponse;
import com.alam.devices.model.Device;

public final class DeviceMapper {

    private DeviceMapper(){

    }

    public static Device toEntity(DeviceRequest request){
        return new Device(request.name(), request.brand(), request.state());
    }

    public static DeviceResponse toResponse(Device device){
        return new DeviceResponse(
                device.getId(),
                device.getName(),
                device.getBrand(),
                device.getState(),
                device.getCreationTime()
        );
    }
}
