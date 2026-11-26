package cn.orchard;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties="spring.datasource.url=jdbc:h2:mem:orchardtest;MODE=MySQL;DB_CLOSE_DELAY=-1")
class OrchardControllerTest {
    @Autowired MockMvc mvc;

    @Test void dashboardReturnsSeededMetrics() throws Exception {
        mvc.perform(get("/api/dashboard"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.orchardCount").value(3))
          .andExpect(jsonPath("$.treeCount").value(2870));
    }

    @Test void invalidOrchardIsRejected() throws Exception {
        mvc.perform(post("/api/orchards").contentType(MediaType.APPLICATION_JSON)
          .content("{\"name\":\"测试园\",\"location\":\"湖州\",\"crop\":\"苹果\",\"area\":0,\"treeCount\":10,\"plantedYear\":2024}"))
          .andExpect(status().isBadRequest());
    }
}
