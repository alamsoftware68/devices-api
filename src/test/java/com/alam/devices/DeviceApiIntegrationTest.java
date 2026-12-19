package com.alam.devices;

import com.alam.devices.repository.DeviceRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DeviceApiIntegrationTest {

    private static final String BASE_URL = "/api/v1/devices";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeviceRepository deviceRepository;

    @BeforeEach
    void cleanDatabase() {
        deviceRepository.deleteAll();
    }

    // Create returns 201 with a Location header and a server-generated creation time
    @Test
    void createDevice_shouldReturn201WithLocation() throws Exception {
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "iPhone 15", "brand": "Apple", "state": "AVAILABLE"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(BASE_URL + "/")))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("iPhone 15"))
                .andExpect(jsonPath("$.creationTime").exists());
    }

    // Invalid input is rejected with 400 and field errors
    @Test
    void createDevice_shouldReturn400_whenNameBlank() throws Exception {
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "brand": "Apple", "state": "AVAILABLE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    // Unknown id returns 404
    @Test
    void getDevice_shouldReturn404_whenNotFound() throws Exception {
        mockMvc.perform(get(BASE_URL + "/999999"))
                .andExpect(status().isNotFound());
    }

    // Filters by brand (case-insensitive) and by state work against the real database
    @Test
    void getDevices_shouldFilterByBrandAndState() throws Exception {
        createDevice("iPhone 15", "Apple", "AVAILABLE");
        createDevice("iPhone 14", "Apple", "IN_USE");
        createDevice("Galaxy S24", "Samsung", "IN_USE");

        mockMvc.perform(get(BASE_URL).param("brand", "apple"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2));

        mockMvc.perform(get(BASE_URL).param("state", "IN_USE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2));

        mockMvc.perform(get(BASE_URL).param("brand", "Apple").param("state", "IN_USE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    // Rule: creation time cannot be updated, a value sent by the client is ignored
    @Test
    void patchDevice_shouldNotChangeCreationTime() throws Exception {
        long id = createDevice("Pixel 9", "Google", "AVAILABLE");
        String original = mockMvc.perform(get(BASE_URL + "/" + id))
                .andReturn().getResponse().getContentAsString();
        String originalCreationTime = JsonPath.read(original, "$.creationTime");

        mockMvc.perform(patch(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"creationTime": "2020-01-01T00:00:00Z"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creationTime").value(originalCreationTime));
    }

    // Rule: name cannot be changed while the device is in use
    @Test
    void patchDevice_shouldReturn409_whenInUseAndNameChanged() throws Exception {
        long id = createDevice("Galaxy S24", "Samsung", "IN_USE");

        mockMvc.perform(patch(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Galaxy S25"}
                                """))
                .andExpect(status().isConflict());
    }

    // Rule: in-use devices cannot be deleted
    @Test
    void deleteDevice_shouldReturn409_whenInUse() throws Exception {
        long id = createDevice("Galaxy S24", "Samsung", "IN_USE");

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isConflict());
    }

    // Available device is deleted (204) and is gone afterwards (404)
    @Test
    void deleteDevice_shouldReturn204_andThen404() throws Exception {
        long id = createDevice("Galaxy S24", "Samsung", "AVAILABLE");

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isNotFound());
    }

    private long createDevice(String name, String brand, String state) throws Exception {
        String body = """
                {"name": "%s", "brand": "%s", "state": "%s"}
                """.formatted(name, brand, state);

        String response = mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }
}
