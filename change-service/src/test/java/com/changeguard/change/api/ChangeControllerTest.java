package com.changeguard.change.api;

import com.changeguard.change.api.dto.ChangeResponse;
import com.changeguard.change.domain.ChangeStatus;
import com.changeguard.change.error.*;
import com.changeguard.change.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Instant;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChangeController.class)
@ActiveProfiles("test")
class ChangeControllerTest {

    @Autowired MockMvc mvc;
    @MockBean ChangeService changes;
    @MockBean DeploymentService deployments;
    @MockBean RollbackService rollbacks;

    @Test
    void creationDonne201AvecLocation() throws Exception {
        when(changes.create(any())).thenReturn(new ChangeResponse(
                7L, "t", "target-app", "p1", ChangeStatus.PENDING_APPROVAL, Instant.now()));

        mvc.perform(post("/api/v1/changes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"targetService\":\"target-app\",\"requestedBy\":\"p1\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/changes/7"));
    }

    @Test
    void titreVideDonne400() throws Exception {
        mvc.perform(post("/api/v1/changes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"targetService\":\"x\",\"requestedBy\":\"y\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void inconnuDonne404() throws Exception {
        when(changes.get(9L)).thenThrow(new ChangeNotFoundException(9L));

        mvc.perform(get("/api/v1/changes/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void etatInvalideDonne409() throws Exception {
        when(rollbacks.rollback(1L)).thenThrow(new InvalidStateException("interdit"));

        mvc.perform(post("/api/v1/changes/1/rollbacks"))
                .andExpect(status().isConflict());
    }

    @Test
    void dependanceIndisponibleDonne503() throws Exception {
        when(deployments.deploy(1L))
                .thenThrow(new DependencyUnavailableException("panne", null));

        mvc.perform(post("/api/v1/changes/1/deployments"))
                .andExpect(status().isServiceUnavailable());
    }
}
