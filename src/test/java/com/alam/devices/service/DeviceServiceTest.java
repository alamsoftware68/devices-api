package com.alam.devices.service;

import com.alam.devices.dto.DevicePatchRequest;
import com.alam.devices.dto.DeviceRequest;
import com.alam.devices.dto.DeviceResponse;
import com.alam.devices.exception.DeviceInUseException;
import com.alam.devices.exception.DeviceNotFoundException;
import com.alam.devices.model.Device;
import com.alam.devices.model.DeviceState;
import com.alam.devices.repository.DeviceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    private DeviceRepository deviceRepository;

    @InjectMocks
    private DeviceService deviceService;

    // Creating a device saves it and returns the same name, brand and state
    @Test
    void create_shouldSaveAndReturnDevice() {
        DeviceRequest request = new DeviceRequest("iPhone 15", "Apple", DeviceState.AVAILABLE);
        when(deviceRepository.save(any(Device.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DeviceResponse response = deviceService.create(request);

        assertThat(response.name()).isEqualTo("iPhone 15");
        assertThat(response.brand()).isEqualTo("Apple");
        assertThat(response.state()).isEqualTo(DeviceState.AVAILABLE);
        verify(deviceRepository).save(any(Device.class));
    }

    // Fetching an unknown id throws DeviceNotFoundException
    @Test
    void getById_shouldThrowNotFound_whenDeviceDoesNotExist() {
        when(deviceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> deviceService.getById(99L))
                .isInstanceOf(DeviceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // Rule: name cannot be changed while the device is in use
    @Test
    void update_shouldThrow_whenDeviceInUseAndNameChanged() {
        Device device = new Device("Galaxy S24", "Samsung", DeviceState.IN_USE);
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(device));
        DeviceRequest request = new DeviceRequest("Galaxy S25", "Samsung", DeviceState.IN_USE);

        assertThatThrownBy(() -> deviceService.update(1L, request))
                .isInstanceOf(DeviceInUseException.class);

        assertThat(device.getName()).isEqualTo("Galaxy S24");
    }

    // Rule: a device in use cannot be deleted, repository delete is never called
    @Test
    void delete_shouldThrow_whenDeviceInUse() {
        Device device = new Device("Galaxy S24", "Samsung", DeviceState.IN_USE);
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(device));

        assertThatThrownBy(() -> deviceService.delete(1L))
                .isInstanceOf(DeviceInUseException.class);

        verify(deviceRepository, never()).delete(any());
    }

    // Fetching an existing id returns the device details
    @Test
    void getById_shouldReturnDevice_whenExists() {
        Device device = new Device("Pixel 9", "Google", DeviceState.AVAILABLE);
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(device));

        DeviceResponse response = deviceService.getById(1L);

        assertThat(response.name()).isEqualTo("Pixel 9");
        assertThat(response.brand()).isEqualTo("Google");
        assertThat(response.state()).isEqualTo(DeviceState.AVAILABLE);
    }

    // Full update changes name, brand and state when the device is not in use
    @Test
    void update_shouldUpdateAllFields_whenDeviceAvailable() {
        Device device = new Device("Galaxy S24", "Samsung", DeviceState.AVAILABLE);
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(device));
        DeviceRequest request = new DeviceRequest("Galaxy S25", "Samsung Electronics", DeviceState.INACTIVE);

        DeviceResponse response = deviceService.update(1L, request);

        assertThat(response.name()).isEqualTo("Galaxy S25");
        assertThat(response.brand()).isEqualTo("Samsung Electronics");
        assertThat(response.state()).isEqualTo(DeviceState.INACTIVE);
    }

    // A device in use can still change its state if name and brand stay the same
    @Test
    void update_shouldAllowStateChange_whenInUseAndNameBrandUnchanged() {
        Device device = new Device("Galaxy S24", "Samsung", DeviceState.IN_USE);
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(device));
        DeviceRequest request = new DeviceRequest("Galaxy S24", "Samsung", DeviceState.AVAILABLE);

        DeviceResponse response = deviceService.update(1L, request);

        assertThat(response.state()).isEqualTo(DeviceState.AVAILABLE);
        assertThat(response.name()).isEqualTo("Galaxy S24");
    }

    // Partial update changes only the fields sent, null fields are kept
    @Test
    void patch_shouldUpdateOnlyGivenFields() {
        Device device = new Device("Galaxy S24", "Samsung", DeviceState.AVAILABLE);
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(device));
        DevicePatchRequest request = new DevicePatchRequest(null, null, DeviceState.IN_USE);

        DeviceResponse response = deviceService.patch(1L, request);

        assertThat(response.state()).isEqualTo(DeviceState.IN_USE);
        assertThat(response.name()).isEqualTo("Galaxy S24");
        assertThat(response.brand()).isEqualTo("Samsung");
    }

    // Rule: brand cannot be changed via patch while the device is in use
    @Test
    void patch_shouldThrow_whenDeviceInUseAndBrandChanged() {
        Device device = new Device("Galaxy S24", "Samsung", DeviceState.IN_USE);
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(device));
        DevicePatchRequest request = new DevicePatchRequest(null, "Apple", null);

        assertThatThrownBy(() -> deviceService.patch(1L, request))
                .isInstanceOf(DeviceInUseException.class);

        assertThat(device.getBrand()).isEqualTo("Samsung");
    }

    // An available device is deleted through the repository
    @Test
    void delete_shouldDelete_whenDeviceAvailable() {
        Device device = new Device("Galaxy S24", "Samsung", DeviceState.AVAILABLE);
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(device));

        deviceService.delete(1L);

        verify(deviceRepository).delete(device);
    }

    // Fetching all devices without filters returns the full page
    @Test
    void getDevices_shouldReturnAll_whenNoFilters() {
        Pageable pageable = PageRequest.of(0, 20);
        Device device = new Device("Pixel 9", "Google", DeviceState.AVAILABLE);
        when(deviceRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(device)));

        Page<DeviceResponse> result = deviceService.getDevices(null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(deviceRepository).findAll(pageable);
    }

    // Filtering by brand uses the brand query
    @Test
    void getDevices_shouldFilterByBrand_whenBrandGiven() {
        Pageable pageable = PageRequest.of(0, 20);
        Device device = new Device("iPhone 15", "Apple", DeviceState.AVAILABLE);
        when(deviceRepository.findByBrand("Apple", pageable)).thenReturn(new PageImpl<>(List.of(device)));

        Page<DeviceResponse> result = deviceService.getDevices("Apple", null, pageable);

        assertThat(result.getContent()).extracting(DeviceResponse::brand).containsOnly("Apple");
        verify(deviceRepository).findByBrand("Apple", pageable);
    }

    // Filtering by state uses the state query
    @Test
    void getDevices_shouldFilterByState_whenStateGiven() {
        Pageable pageable = PageRequest.of(0, 20);
        Device device = new Device("Galaxy S24", "Samsung", DeviceState.IN_USE);
        when(deviceRepository.findByState(DeviceState.IN_USE, pageable)).thenReturn(new PageImpl<>(List.of(device)));

        Page<DeviceResponse> result = deviceService.getDevices(null, DeviceState.IN_USE, pageable);

        assertThat(result.getContent()).extracting(DeviceResponse::state).containsOnly(DeviceState.IN_USE);
        verify(deviceRepository).findByState(DeviceState.IN_USE, pageable);
    }
}