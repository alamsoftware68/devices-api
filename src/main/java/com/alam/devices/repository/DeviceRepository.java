package com.alam.devices.repository;

import com.alam.devices.model.Device;
import com.alam.devices.model.DeviceState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    Page<Device> findByBrand(String brand, Pageable pageable);
    Page<Device> findByState(DeviceState state, Pageable pageable);
    Page<Device> findByBrandAndState(String brand, DeviceState state, Pageable pageable);
}
