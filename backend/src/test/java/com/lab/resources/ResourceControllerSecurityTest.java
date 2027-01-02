package com.lab.resources;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.mockito.Mockito.isNull;

import com.lab.config.SecurityConfig;
import com.lab.identity.FacultyManagementService;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.Authentication;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ResourceController.class, ResourceManagementController.class})
@Import(SecurityConfig.class)
class ResourceControllerSecurityTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ResourceCatalogService resourceCatalogService;

    @MockitoBean
    private ResourceManagementService resourceManagementService;

    @MockitoBean
    private ResourceImageStorage imageStorage;

    @MockitoBean
    private FacultyManagementService facultyManagementService;

    @MockitoBean
    private CategoryManagementService categoryManagementService;

    @Test
    @WithMockUser(roles = "FACULTY")
    void showsCatalogToLoggedInUsers() throws Exception {
        when(resourceCatalogService.listResources(any())).thenReturn(List.of());

        mockMvc.perform(get("/resources"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/resources/list.jsp"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void showsResourceDetailsToLoggedInUsers() throws Exception {
        when(resourceCatalogService.getResource(any(), eq(7L))).thenReturn(laboratory());

        mockMvc.perform(get("/resources/7"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/resources/detail.jsp"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void servesResourceImageToLoggedInUsers() throws Exception {
        byte[] image = new byte[] {1, 2, 3};
        when(resourceCatalogService.getImagePath(any(), eq(7L))).thenReturn("lab.png");
        when(imageStorage.load("lab.png"))
                .thenReturn(Optional.of(new ResourceImageStorage.StoredImage(image, MediaType.IMAGE_PNG)));

        mockMvc.perform(get("/resources/7/image"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(image));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    void rendersNotFoundPageForMissingResource() throws Exception {
        when(resourceCatalogService.getResource(any(), eq(42L))).thenThrow(new ResourceNotFoundException(42L));

        mockMvc.perform(get("/resources/42"))
                .andExpect(status().isNotFound())
                .andExpect(forwardedUrl("/WEB-INF/views/error.jsp"));
    }

    @Test
    void redirectsAnonymousCatalogVisitorsToLogin() throws Exception {
        mockMvc.perform(get("/resources")).andExpect(redirectedUrl("/login"));
    }

    @Test
    void redirectsAnonymousManagementVisitorsToLogin() throws Exception {
        mockMvc.perform(get("/lab/resources")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void deniesStudentsManagementPages() throws Exception {
        mockMvc.perform(get("/lab/resources")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "labadmin@example.edu", roles = "LAB_ADMIN")
    void showsManagedResourcesToLabAdmins() throws Exception {
        when(resourceManagementService.listResources(any(Authentication.class))).thenReturn(List.of());

        mockMvc.perform(get("/lab/resources"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/resources/manage.jsp"));
    }

    @Test
    @WithMockUser(roles = "LAB_ADMIN")
    void doesNotExposeRemovedResourceJsonEndpoints() throws Exception {
        mockMvc.perform(get("/api/resources")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/lab/resources")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "labadmin@example.edu", roles = "LAB_ADMIN")
    void opensCreateFormWithSelectedType() throws Exception {
        mockMvc.perform(get("/lab/resources/new").param("type", "MEETING_ROOM"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/resources/form.jsp"));
    }

    @Test
    @WithMockUser(username = "labadmin@example.edu", roles = "LAB_ADMIN")
    void createsResourceFromFormAndRedirects() throws Exception {
        when(resourceManagementService.createResource(
                        any(Authentication.class), any(ResourceWriteRequest.class), isNull()))
                .thenReturn(laboratory());

        mockMvc.perform(post("/lab/resources/create")
                        .param("type", "LABORATORY")
                        .param("name", "Robotics Lab")
                        .param("openTime", "08:00")
                        .param("closeTime", "18:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lab/resources"));

        verify(resourceManagementService).createResource(
                any(Authentication.class), any(ResourceWriteRequest.class), isNull());
    }

    @Test
    @WithMockUser(username = "labadmin@example.edu", roles = "LAB_ADMIN")
    void replacesResourceImageOnMultipartUpdate() throws Exception {
        MockMultipartFile image =
                new MockMultipartFile("image", "room.png", "image/png", new byte[] {1, 2, 3});
        when(resourceManagementService.getImagePath(any(Authentication.class), eq(7L))).thenReturn("old.png");
        when(imageStorage.store(image)).thenReturn("new.png");
        when(resourceManagementService.updateResource(
                        any(Authentication.class), eq(7L), any(ResourceWriteRequest.class), eq("new.png"), eq(false)))
                .thenReturn(laboratory());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/lab/resources/7/update")
                        .file(image)
                        .param("type", "LABORATORY")
                        .param("name", "Robotics Lab")
                        .param("openTime", "08:00")
                        .param("closeTime", "18:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lab/resources"));

        verify(resourceManagementService).updateResource(
                any(Authentication.class), eq(7L), any(ResourceWriteRequest.class), eq("new.png"), eq(false));
        verify(imageStorage).delete("old.png");
    }

    @Test
    @WithMockUser(username = "labadmin@example.edu", roles = "LAB_ADMIN")
    void removesCurrentResourceImage() throws Exception {
        when(resourceManagementService.getImagePath(any(Authentication.class), eq(7L))).thenReturn("old.png");
        when(resourceManagementService.updateResource(
                        any(Authentication.class), eq(7L), any(ResourceWriteRequest.class), isNull(), eq(true)))
                .thenReturn(laboratory());

        mockMvc.perform(post("/lab/resources/7/update")
                        .param("type", "LABORATORY")
                        .param("name", "Robotics Lab")
                        .param("openTime", "08:00")
                        .param("closeTime", "18:00")
                        .param("removeImage", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lab/resources"));

        verify(resourceManagementService).updateResource(
                any(Authentication.class), eq(7L), any(ResourceWriteRequest.class), isNull(), eq(true));
        verify(imageStorage).delete("old.png");
    }

    @Test
    @WithMockUser(username = "labadmin@example.edu", roles = "LAB_ADMIN")
    void showsWhyADeleteWasRefusedOnTheManagementPage() throws Exception {
        doThrow(new ResourceConflictException("Still booked"))
                .when(resourceManagementService).deleteResource(any(Authentication.class), eq(7L));

        mockMvc.perform(post("/lab/resources/7/delete"))
                .andExpect(redirectedUrl("/lab/resources"))
                .andExpect(flash().attribute("error", "Still booked"));
    }

    @Test
    @WithMockUser(username = "labadmin@example.edu", roles = "LAB_ADMIN")
    void redisplaysCreateFormForInvalidInput() throws Exception {
        mockMvc.perform(post("/lab/resources/create")
                        .param("type", "LABORATORY")
                        .param("name", " ")
                        .param("openTime", "18:00")
                        .param("closeTime", "08:00"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/WEB-INF/views/resources/form.jsp"));
    }

    @Test
    @WithMockUser(username = "labadmin@example.edu", roles = "LAB_ADMIN")
    void maintenanceFormPostsThroughServiceAndRedirectsBackToWindow() throws Exception {
        when(resourceManagementService.listResources(any(Authentication.class))).thenReturn(List.of());
        when(resourceManagementService.listMaintenanceWindows(any(Authentication.class), eq(7L)))
                .thenReturn(List.of());
        when(resourceManagementService.createMaintenanceWindow(
                        any(Authentication.class), eq(7L), any(MaintenanceWindowWriteRequest.class)))
                .thenReturn(new MaintenanceWindowResponse(
                        3L,
                        7L,
                        LocalDateTime.of(2026, 12, 20, 14, 0),
                        LocalDateTime.of(2026, 12, 20, 16, 0),
                        "Repair"));

        mockMvc.perform(post("/lab/resources/7/maintenance")
                        .param("startTime", "2026-12-20T14:00")
                        .param("endTime", "2026-12-20T16:00")
                        .param("reason", "Repair"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lab/resources?maintenanceFor=7"));
    }

    @Test
    @WithMockUser(username = "labadmin@example.edu", roles = "LAB_ADMIN")
    void statusActionPostsThroughServiceAndRedirects() throws Exception {
        when(resourceManagementService.activate(any(Authentication.class), eq(7L))).thenReturn(laboratory());

        mockMvc.perform(post("/lab/resources/7/status/activate"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lab/resources"));
    }

    private static ResourceDetailResponse laboratory() {
        return new ResourceDetailResponse(
                7L,
                ResourceType.LABORATORY,
                "Robotics Lab",
                "Lab description",
                3L,
                "Robotics",
                "Building A",
                20,
                ResourceStatus.AVAILABLE,
                LocalTime.of(8, 0),
                LocalTime.of(18, 0),
                null,
                null,
                null,
                new ResourceDetailResponse.LaboratoryDetails("L-7", "Dr. Example", 16, "Robotics"));
    }
}
