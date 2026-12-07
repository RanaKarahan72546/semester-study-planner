package pl.vistula.planner;

import java.time.LocalDate;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:plannertest;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class TaskApiTest {
    @Autowired MockMvc mvc;
    @Autowired TaskRepository repository;
    @Autowired ObjectMapper mapper;
    @BeforeEach void clear() { repository.deleteAll(); }
    private String body(String title, String due, String priority, String status) throws Exception {
        return mapper.writeValueAsString(Map.of("title",title,"course","Databases","notes","Review joins",
                "dueDate",due,"priority",priority,"status",status));
    }
    private long create(String title, String due, String priority, String status) throws Exception {
        String response = mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                .content(body(title,due,priority,status)))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("id").asLong();
    }
    @Test void completeCrudLifecycle() throws Exception {
        long id = create("Read SQL",TaskService.today().toString(),"HIGH","TODO");
        mvc.perform(get("/api/tasks/"+id)).andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Read SQL"));
        mvc.perform(put("/api/tasks/"+id).contentType(MediaType.APPLICATION_JSON)
                .content(body("Review SQL",TaskService.today().toString(),"LOW","IN_PROGRESS")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Review SQL"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(delete("/api/tasks/"+id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/tasks/"+id)).andExpect(status().isNotFound());
    }
    @Test void combinesSearchPriorityAndStatusFilters() throws Exception {
        String date=TaskService.today().toString();
        create("Read SQL",date,"HIGH","TODO");create("Read Java",date,"LOW","DONE");
        mvc.perform(get("/api/tasks").param("q","sql").param("priority","HIGH").param("status","TODO"))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].title").value("Read SQL"));
        mvc.perform(get("/api/tasks").param("q","DATABASES"))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/tasks").param("status","IN_PROGRESS"))
                .andExpect(jsonPath("$.length()").value(0));
    }
    @Test void overdueIgnoresCompletedTasksAndTodaysDeadline() throws Exception {
        String yesterday=TaskService.today().minusDays(1).toString();
        create("Late",yesterday,"HIGH","TODO");create("Already done",yesterday,"LOW","DONE");
        create("Today",TaskService.today().toString(),"MEDIUM","TODO");
        mvc.perform(get("/api/tasks").param("overdue","true"))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].title").value("Late"));
        mvc.perform(get("/api/tasks/summary")).andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.completed").value(1)).andExpect(jsonPath("$.open").value(2))
                .andExpect(jsonPath("$.overdue").value(1)).andExpect(jsonPath("$.timeZone").value("Europe/Warsaw"));
    }
    @Test void acceptsOptionalNotesAndDateAndTrimsText() throws Exception {
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"  Read  \",\"course\":\" Java \",\"priority\":\"LOW\",\"status\":\"TODO\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("Read"))
                .andExpect(jsonPath("$.course").value("Java")).andExpect(jsonPath("$.notes").value(""));
    }
    @Test void rejectsInvalidInputAndMalformedFilters() throws Exception {
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                .content(body("  ","2026-12-10","HIGH","TODO"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                .content(body("Read","not-a-date","HIGH","TODO"))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/tasks").param("status","UNKNOWN")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/tasks/not-an-id")).andExpect(status().isBadRequest());
    }
    @Test void missingRecordsAndPublicPagesHaveCorrectResponses() throws Exception {
        mvc.perform(delete("/api/tasks/999999")).andExpect(status().isNotFound());
        mvc.perform(put("/api/tasks/999999").contentType(MediaType.APPLICATION_JSON)
                .content(body("Read",TaskService.today().toString(),"HIGH","TODO")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
        mvc.perform(get("/api/info")).andExpect(status().isOk())
                .andExpect(jsonPath("$.teamStudentIds[0]").value("72546"));
        mvc.perform(get("/api/tasks/summary")).andExpect(jsonPath("$.total").value(0));
    }
}
