package com.alam.devices.service;

import com.alam.devices.dto.DevicePatchRequest;
import com.alam.devices.dto.DeviceRequest;
import com.alam.devices.dto.DeviceResponse;
import com.alam.devices.exception.DeviceInUseException;
import com.alam.devices.exception.DeviceNotFoundException;
import com.alam.devices.mapper.DeviceMapper;
import com.alam.devices.model.Device;
import com.alam.devices.model.DeviceState;
import com.alam.devices.repository.DeviceRepository;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import org.slf4j.Logger;

@Service
@Transactional(readOnly = true)
public class DeviceService {

    private static final Logger log = LoggerFactory.getLogger(DeviceService.class);

    private final DeviceRepository deviceRepository;

    public DeviceService(DeviceRepository deviceRepository){
        this.deviceRepository = deviceRepository;
    }

    @Transactional
    public DeviceResponse create(DeviceRequest request){
        Device saved = deviceRepository.save(DeviceMapper.toEntity(request));
        log.info("Created device with id {}", saved.getId());
        return DeviceMapper.toResponse(saved);
    }

    private Device findDevice(Long id) {
        return deviceRepository.findById(id)
                .orElseThrow(() -> new DeviceNotFoundException(id));
    }

    public DeviceResponse getById(Long id){
        return DeviceMapper.toResponse(findDevice(id));
    }

    public Page<DeviceResponse> getDevices(String brand, DeviceState state, Pageable pageable) {
        boolean hasBrand = StringUtils.hasText(brand);
        Page<Device> devices;

        if (hasBrand && state != null) {
            devices = deviceRepository.findByBrandAndState(brand, state, pageable);
        } else if (hasBrand) {
            devices = deviceRepository.findByBrand(brand, pageable);
        } else if (state != null) {
            devices = deviceRepository.findByState(state, pageable);
        } else {
            devices = deviceRepository.findAll(pageable);
        }
        return devices.map(DeviceMapper::toResponse);
    }

    @Transactional
    public DeviceResponse update(Long id, DeviceRequest request) {
        Device device = findDevice(id);
        validateNameAndBrandChange(device, request.name(), request.brand());

        device.setName(request.name());
        device.setBrand(request.brand());
        device.setState(request.state());

        log.info("Updated device with id {}", id);
        return DeviceMapper.toResponse(device);
    }

    private void validateNameAndBrandChange(Device device, String newName, String newBrand) {
        boolean nameOrBrandChanged = !device.getName().equals(newName)
                || !device.getBrand().equals(newBrand);

        if (device.getState() == DeviceState.IN_USE && nameOrBrandChanged) {
            throw new DeviceInUseException("Name and brand cannot be updated while the device is in use");
        }

    }

    @Transactional
    public DeviceResponse patch(Long id, DevicePatchRequest request) {
        Device device = findDevice(id);

        String newName = request.name() != null ? request.name() : device.getName();
        String newBrand = request.brand() != null ? request.brand() : device.getBrand();
        validateNameAndBrandChange(device, newName, newBrand);

        device.setName(newName);
        device.setBrand(newBrand);
        if (request.state() != null) {
            device.setState(request.state());
        }

        log.info("Patched device with id {}", id);
        return DeviceMapper.toResponse(device);
    }

    @Transactional
    public void delete(Long id) {
        Device device = findDevice(id);

        if (device.getState() == DeviceState.IN_USE) {
            throw new DeviceInUseException("Device with id " + id + " is in use and cannot be deleted");
        }

        deviceRepository.delete(device);
        log.info("Deleted device with id {}", id);
    }

}
