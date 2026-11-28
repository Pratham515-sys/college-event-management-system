package com.college.events;

import com.college.events.model.Event;
import com.college.events.repository.EventRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end tests of the REST API against an in-memory H2 database:
 * coordinator creates event -> admin approves -> students register (with waitlist) ->
 * attendance -> certificate PDF -> feedback, plus the main security rules.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EventWorkflowIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EventRepository eventRepository;

    // ─── helpers ────────────────────────────────────────────────────────

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@test.edu";
    }

    private String register(String name, String email, String role) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", name, "email", email,
                                "password", "secret123", "department", "CSE", "role", role))))
                .andExpect(status().isOk()).andReturn();
        return read(r).get("token").asText();
    }

    private String login(String email, String password) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn();
        return read(r).get("token").asText();
    }

    private JsonNode read(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder b, String token) {
        return b.header("Authorization", "Bearer " + token);
    }

    private MockHttpServletRequestBuilder jsonBody(MockHttpServletRequestBuilder b, Object body) throws Exception {
        return b.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }

    private Map<String, Object> eventBody(LocalDate date, int capacity) {
        return Map.of("title", "Test Event", "description", "desc", "eventDate", date.toString(),
                "startTime", "10:00", "endTime", "12:00", "venue", "Hall A",
                "maxCapacity", capacity, "categoryId", 1);
    }

    private long createAndApproveEvent(String coord, String admin, LocalDate date, int capacity) throws Exception {
        long eventId = read(mvc.perform(jsonBody(auth(post("/api/events"), coord), eventBody(date, capacity)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("PENDING"))
                .andReturn()).get("id").asLong();

        long approvalId = read(mvc.perform(auth(get("/api/approvals/events/" + eventId), admin))
                .andExpect(status().isOk()).andReturn()).get("id").asLong();

        mvc.perform(jsonBody(auth(put("/api/approvals/" + approvalId), admin),
                        Map.of("status", "APPROVED", "reviewComments", "ok")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        return eventId;
    }

    // ─── tests ──────────────────────────────────────────────────────────

    @Test
    void publicEndpointsWorkWithoutLogin() throws Exception {
        mvc.perform(get("/api/categories")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].events").doesNotExist());
        mvc.perform(get("/api/events/upcoming")).andExpect(status().isOk());
        mvc.perform(get("/")).andExpect(status().isOk());
    }

    @Test
    void invalidTokenIsTreatedAsAnonymous() throws Exception {
        mvc.perform(get("/api/events/upcoming").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notifications").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        mvc.perform(jsonBody(post("/api/auth/login"), Map.of("email", "admin@college.edu", "password", "wrong")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void cannotSelfRegisterAsAdmin() throws Exception {
        mvc.perform(jsonBody(post("/api/auth/register"), Map.of("name", "Hacker", "email", unique("h"),
                        "password", "secret123", "role", "ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void validationErrorsAreReported() throws Exception {
        mvc.perform(jsonBody(post("/api/auth/register"), Map.of("name", "", "email", "not-an-email", "password", "1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void studentCannotCreateEvents() throws Exception {
        String student = register("Stu", unique("s"), "STUDENT");
        mvc.perform(jsonBody(auth(post("/api/events"), student), eventBody(LocalDate.now().plusDays(3), 10)))
                .andExpect(status().isForbidden());
    }

    @Test
    void eventValidationRules() throws Exception {
        String coord = register("Coord", unique("c"), "COORDINATOR");
        mvc.perform(jsonBody(auth(post("/api/events"), coord), eventBody(LocalDate.now().minusDays(1), 10)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Event date cannot be in the past"));
    }

    @Test
    void fullEventLifecycle() throws Exception {
        String admin = login("admin@college.edu", "Admin@123");
        String coord = register("Priya", unique("coord"), "COORDINATOR");
        String rahul = register("Rahul", unique("rahul"), "STUDENT");
        String anita = register("Anita", unique("anita"), "STUDENT");

        // Unapproved events are hidden and closed for registration
        long pendingId = read(mvc.perform(jsonBody(auth(post("/api/events"), coord), eventBody(LocalDate.now().plusDays(2), 5)))
                .andReturn()).get("id").asLong();
        mvc.perform(auth(post("/api/registrations/events/" + pendingId), rahul))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("This event has not been approved yet"));
        mvc.perform(get("/api/events/" + pendingId)).andExpect(status().isNotFound());

        // Approved event with 1 seat -> second student is waitlisted
        long eventId = createAndApproveEvent(coord, admin, LocalDate.now(), 1);
        long rahulReg = read(mvc.perform(auth(post("/api/registrations/events/" + eventId), rahul))
                .andExpect(jsonPath("$.status").value("REGISTERED")).andReturn()).get("id").asLong();
        mvc.perform(auth(post("/api/registrations/events/" + eventId), anita))
                .andExpect(jsonPath("$.status").value("WAITLISTED"));
        mvc.perform(auth(post("/api/registrations/events/" + eventId), rahul))
                .andExpect(status().isBadRequest());

        // Rahul cancels -> Anita is promoted automatically
        mvc.perform(auth(delete("/api/registrations/" + rahulReg), rahul)).andExpect(status().isNoContent());
        JsonNode anitaRegs = read(mvc.perform(auth(get("/api/registrations/my"), anita)).andReturn());
        assertThat(anitaRegs.get(0).get("status").asText()).isEqualTo("REGISTERED");
        long anitaReg = anitaRegs.get(0).get("id").asLong();

        // Rahul re-registers -> waitlisted (seat is taken)
        mvc.perform(auth(post("/api/registrations/events/" + eventId), rahul))
                .andExpect(jsonPath("$.status").value("WAITLISTED"));

        // Coordinator increases capacity -> Rahul promoted
        Map<String, Object> bigger = new java.util.HashMap<>(eventBody(LocalDate.now(), 2));
        mvc.perform(jsonBody(auth(put("/api/events/" + eventId), coord), bigger)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/registrations/my"), rahul))
                .andExpect(jsonPath("$[0].status").value("REGISTERED"));

        // Another coordinator may not see this event's registrations
        String otherCoord = register("Other", unique("other"), "COORDINATOR");
        mvc.perform(auth(get("/api/registrations/events/" + eventId), otherCoord)).andExpect(status().isBadRequest());

        // Attendance + certificate
        mvc.perform(jsonBody(auth(post("/api/attendance"), coord),
                        Map.of("registrationId", anitaReg, "status", "PRESENT", "checkInMethod", "MANUAL")))
                .andExpect(status().isOk());
        JsonNode bulk = read(mvc.perform(auth(post("/api/certificates/events/" + eventId), coord))
                .andExpect(status().isOk()).andReturn());
        assertThat(bulk.get("issued").asInt()).isEqualTo(1);
        String certNo = bulk.get("certificates").get(0).get("certificateNumber").asText();

        // Certificate PDF: owner can download, other students cannot; anyone can verify
        MvcResult pdf = mvc.perform(auth(get("/api/certificates/" + certNo + "/pdf"), anita))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF)).andReturn();
        assertThat(new String(pdf.getResponse().getContentAsByteArray(), 0, 5)).isEqualTo("%PDF-");
        mvc.perform(auth(get("/api/certificates/" + certNo + "/pdf"), rahul)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/certificates/verify/" + certNo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.studentName").value("Anita"));

        // Feedback: attendee can, non-attendee can't, only once
        mvc.perform(jsonBody(auth(post("/api/feedback"), anita), Map.of("eventId", eventId, "rating", 4, "comments", "Nice")))
                .andExpect(status().isOk());
        mvc.perform(jsonBody(auth(post("/api/feedback"), anita), Map.of("eventId", eventId, "rating", 5)))
                .andExpect(status().isBadRequest());
        mvc.perform(jsonBody(auth(post("/api/feedback"), rahul), Map.of("eventId", eventId, "rating", 5)))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/feedback/events/" + eventId + "/rating"))
                .andExpect(jsonPath("$.averageRating").value(4.0));

        // Notifications were created and can be read
        mvc.perform(auth(get("/api/notifications/unread-count"), anita))
                .andExpect(jsonPath("$.count").isNumber());
        mvc.perform(auth(put("/api/notifications/read-all"), anita)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/notifications/unread-count"), anita)).andExpect(jsonPath("$.count").value(0));

        // Admin dashboard
        mvc.perform(auth(get("/api/admin/stats"), admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.certificatesIssued").value(1));
        mvc.perform(auth(get("/api/admin/users"), admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].password").doesNotExist());
        mvc.perform(auth(get("/api/admin/stats"), coord)).andExpect(status().isForbidden());
    }

    @Test
    void attendanceCannotBeMarkedBeforeEventDate() throws Exception {
        String admin = login("admin@college.edu", "Admin@123");
        String coord = register("C", unique("c2"), "COORDINATOR");
        String stu = register("S", unique("s2"), "STUDENT");
        long eventId = createAndApproveEvent(coord, admin, LocalDate.now().plusDays(5), 10);
        long reg = read(mvc.perform(auth(post("/api/registrations/events/" + eventId), stu)).andReturn()).get("id").asLong();
        mvc.perform(jsonBody(auth(post("/api/attendance"), coord),
                        Map.of("registrationId", reg, "status", "PRESENT", "checkInMethod", "MANUAL")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cancellingEventNotifiesAndBlocksRegistration() throws Exception {
        String admin = login("admin@college.edu", "Admin@123");
        String coord = register("C", unique("c3"), "COORDINATOR");
        String stu = register("S", unique("s3"), "STUDENT");
        long eventId = createAndApproveEvent(coord, admin, LocalDate.now().plusDays(5), 10);
        mvc.perform(auth(post("/api/registrations/events/" + eventId), stu)).andExpect(status().isOk());

        mvc.perform(auth(delete("/api/events/" + eventId), coord)).andExpect(status().isNoContent());
        assertThat(eventRepository.findById(eventId).orElseThrow().getStatus()).isEqualTo(Event.EventStatus.CANCELLED);
        mvc.perform(auth(get("/api/notifications"), stu))
                .andExpect(jsonPath("$[0].type").value("EVENT_CANCELLED"));
    }

    @Test
    void imageUploadAndServing() throws Exception {
        String admin = login("admin@college.edu", "Admin@123");
        String coord = register("C", unique("c4"), "COORDINATOR");
        long eventId = createAndApproveEvent(coord, admin, LocalDate.now().plusDays(5), 10);

        MockMultipartFile png = new MockMultipartFile("file", "../../evil.png", "image/png", new byte[]{1, 2, 3});
        JsonNode img = read(mvc.perform(multipart("/api/events/" + eventId + "/images").file(png)
                        .header("Authorization", "Bearer " + coord))
                .andExpect(status().isOk()).andReturn());
        String url = img.get("imageUrl").asText();
        assertThat(url).startsWith("/uploads/events/" + eventId + "/").doesNotContain("..");
        mvc.perform(get(url)).andExpect(status().isOk());
        mvc.perform(get("/api/events/" + eventId)).andExpect(jsonPath("$.coverImageUrl").value(url));

        MockMultipartFile txt = new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{1});
        mvc.perform(multipart("/api/events/" + eventId + "/images").file(txt).header("Authorization", "Bearer " + coord))
                .andExpect(status().isBadRequest());

        mvc.perform(auth(delete("/api/events/" + eventId + "/images/" + img.get("id").asLong()), coord))
                .andExpect(status().isNoContent());
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void categoryWithEventsCannotBeDeleted() throws Exception {
        String admin = login("admin@college.edu", "Admin@123");
        String coord = register("C", unique("c5"), "COORDINATOR");
        mvc.perform(jsonBody(auth(post("/api/events"), coord), eventBody(LocalDate.now().plusDays(5), 10)))
                .andExpect(status().isOk());
        mvc.perform(auth(delete("/api/categories/1"), admin)).andExpect(status().isBadRequest());
    }
}
