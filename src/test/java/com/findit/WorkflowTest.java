package com.findit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.findit.repository.UserRepository;
import com.findit.security.JwtService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class WorkflowTest {
    private static final String KEY = Base64.getEncoder().encodeToString(new SecureRandom().generateSeed(32));
    private static final String MATCHES = "/api/matches/my-matches";
    private static final ObjectMapper JSON = new ObjectMapper();

    @DynamicPropertySource
    static void isolatedConfiguration(DynamicPropertyRegistry config) {
        config.add("jwt.secret", () -> KEY);
        config.add("jina.api.key", () -> "");
        String port = System.getenv("FINDIT_TEST_PG_PORT");
        if (port != null) {
            int localPort = Integer.parseInt(port);
            if (localPort < 49152 || localPort > 65535) throw new IllegalArgumentException("Expected temporary port");
            config.add("spring.datasource.url", () -> "jdbc:postgresql://127.0.0.1:" + localPort + "/findit_ephemeral_test");
            config.add("spring.datasource.username", () -> "findit_test");
            config.add("spring.datasource.password", () -> System.getenv("FINDIT_TEST_PG_PASSWORD"));
            config.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
            config.add("spring.jpa.hibernate.ddl-auto", () -> "update");
        }
    }

    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    MockMvc mvc;

    @BeforeEach
    void init() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }

    JsonNode call(MockHttpServletRequestBuilder request, String token, int expected) throws Exception {
        if (token != null) request.header("Authorization", "Bearer " + token);
        var response = mvc.perform(request).andReturn().getResponse();
        assertEquals(expected, response.getStatus());
        if (!String.valueOf(response.getContentType()).contains("json")) return JSON.nullNode();
        JsonNode root = JSON.readTree(response.getContentAsByteArray());
        return root.has("data") ? root.path("data") : root;
    }

    String register(String email) throws Exception {
        var payload = JSON.writeValueAsString(Map.of("email", email, "fullName", "Test account",
                "password", UUID.randomUUID().toString(), "phone", "1234567890"));
        call(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload), null, 201);
        return call(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(payload),
                null, 200).get("token").asText();
    }

    String account() throws Exception {
        return register(UUID.randomUUID() + "@example.org");
    }

    JsonNode report(String token, boolean lost, Long id, String name, String colour, int expected) throws Exception {
        String path = "/api/items/" + (lost ? "lost" : "found");
        var body = Map.of("itemName", name, "category", name, "location", name, "brand", name,
                "colour", colour, lost ? "dateLost" : "dateFound", "2026-01-01");
        var request = id == null ? post(path) : put(path + "/" + id);
        return call(request.contentType(MediaType.APPLICATION_JSON).content(JSON.writeValueAsString(body)), token, expected);
    }

    long submit(String token, long match, int expected) throws Exception {
        return call(post("/api/claims").contentType(MediaType.APPLICATION_JSON)
                .content(JSON.writeValueAsString(Map.of("matchId", match, "claimMessage", "Hidden mark"))),
                token, expected).path("id").asLong();
    }

    @Test void editsRecalculateAndRemoveObsoletePairs() throws Exception {
        String a = account(), b = account(), name = UUID.randomUUID().toString();
        long lost = report(a, true, null, name, "blue", 201).get("id").asLong();
        report(a, false, null, name, "blue", 201);
        assertTrue(call(get(MATCHES), a, 200).isEmpty());
        long found = report(b, false, null, name + "different", "red", 201).get("id").asLong();
        report(b, false, found, name, "blue", 200);
        var match = call(get(MATCHES), a, 200).get(0);
        assertEquals(100, match.get("similarityScore").asInt());
        int notifications = call(get("/api/notifications"), a, 200).size();
        report(a, true, lost, name, "red", 200);
        var rescored = call(get(MATCHES), a, 200);
        assertEquals(1, rescored.size());
        assertEquals(match.get("id"), rescored.get(0).get("id"));
        assertEquals(85, rescored.get(0).get("similarityScore").asInt());
        assertEquals(notifications, call(get("/api/notifications"), a, 200).size());
        report(b, false, found, UUID.randomUUID().toString(), "grey", 200);
        assertTrue(call(get(MATCHES), a, 200).isEmpty());
    }

    @Test void editedPairPreservesHistoryButBlocksStaleApproval() throws Exception {
        String a = account(), b = account(), name = UUID.randomUUID().toString();
        report(a, true, null, name, "red", 201);
        long found = report(b, false, null, name, "red", 201).get("id").asLong();
        long match = call(get(MATCHES), a, 200).get(0).get("id").asLong();
        long claim = submit(a, match, 201);
        report(b, false, found, UUID.randomUUID().toString(), "black", 200);
        assertEquals("REJECTED", call(get(MATCHES), a, 200).get(0).get("status").asText());
        call(put("/api/claims/" + claim + "/approve"), b, 409);
        call(put("/api/claims/" + claim + "/reject"), b, 200);
        call(get("/api/claims/" + claim + "/contact"), a, 409);
        report(b, false, found, name, "red", 200);
        assertEquals("PENDING", call(get(MATCHES), a, 200).get(0).get("status").asText());
        assertEquals("REJECTED", call(get("/api/claims/submitted"), a, 200).get(0).get("status").asText());
        submit(a, match, 201);
    }

    @Test void disabledAccountCannotLogInOrReuseAnExistingToken() throws Exception {
        String email = UUID.randomUUID() + "@example.org";
        String credentials = JSON.writeValueAsString(Map.of("email", email, "fullName", "Disabled account",
                "password", UUID.randomUUID().toString()));
        call(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials), null, 201);
        String token = call(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credentials), null, 200).get("token").asText();
        var account = users.findByEmail(email).orElseThrow();
        account.setActive(false);
        users.save(account);
        call(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials), null, 401);
        call(get(MATCHES), token, 401);
    }

    @Test void adminRoleDoesNotImplicitlyGrantUserOnlyActions() throws Exception {
        String email = UUID.randomUUID() + "@example.org";
        String token = register(email);
        var account = users.findByEmail(email).orElseThrow();
        account.setRole(com.findit.enums.UserRole.ADMIN);
        users.save(account);
        call(get("/api/claims/submitted"), token, 403);
        call(get("/api/notifications"), token, 403);
        call(get("/api/users/contact-preferences"), token, 403);
        call(get(MATCHES), token, 200);
    }

    @Test void expiredAndInvalidAuthentication() throws Exception {
        String email = UUID.randomUUID() + "@example.org";
        register(email);
        var expired = new JwtService(KEY, -60000).generateToken(users.findByEmail(email).orElseThrow());
        call(get(MATCHES), null, 401);
        call(get(MATCHES), "invalid", 401);
        call(get(MATCHES), expired, 401);
    }

    @Test void competingClaimsAndHandover() throws Exception {
        String a = account(), b = account(), finder = account(), name = UUID.randomUUID().toString();
        report(a, true, null, name, "blue", 201);
        report(b, true, null, name, "blue", 201);
        long found = report(finder, false, null, name, "blue", 201).get("id").asLong();
        long first = call(get(MATCHES), a, 200).get(0).get("id").asLong();
        long second = call(get(MATCHES), b, 200).get(0).get("id").asLong();
        assertEquals(2, call(get("/api/notifications"), finder, 200).size());
        assertEquals(1, call(get("/api/notifications"), a, 200).size());
        submit(b, first, 403);
        long one = submit(a, first, 201);
        submit(a, first, 409);
        long two = submit(b, second, 201);
        call(get("/api/claims/" + one + "/contact"), a, 409);
        call(put("/api/claims/" + one + "/approve"), a, 403);

        var gate = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> attempts = new ArrayList<>();
            for (long claim : List.of(one, two)) {
                attempts.add(pool.submit(() -> {
                    gate.await(10, TimeUnit.SECONDS);
                    return mvc.perform(put("/api/claims/" + claim + "/approve")
                            .header("Authorization", "Bearer " + finder)).andReturn().getResponse().getStatus();
                }));
            }
            int status = attempts.get(0).get(20, TimeUnit.SECONDS);
            int other = attempts.get(1).get(20, TimeUnit.SECONDS);
            assertEquals(200, Math.min(status, other));
            assertEquals(409, Math.max(status, other));
        }

        boolean won = call(get("/api/claims/submitted"), a, 200).get(0).get("status").asText().equals("ACCEPTED");
        String winner = won ? a : b, loser = won ? b : a;
        String claim = "/api/claims/" + (won ? one : two);
        assertEquals("CONFIRMED", call(get(MATCHES), winner, 200).get(0).get("status").asText());
        assertEquals("REJECTED", call(get("/api/claims/submitted"), loser, 200).get(0).get("status").asText());
        assertEquals("CLAIMED", call(get("/api/items/found/my-items"), finder, 200).get(0).get("status").asText());
        submit(loser, won ? second : first, 409);
        call(get(claim + "/contact"), loser, 403);
        call(get("/api/claims/" + (won ? two : one) + "/contact"), loser, 409);
        assertFalse(call(get(claim + "/contact"), winner, 200).hasNonNull("email"));
        for (String actor : List.of(finder, winner)) {
            call(put("/api/users/contact-preferences").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"shareEmail\":true,\"sharePhone\":false}"), actor, 200);
        }
        var contact = call(get(claim + "/contact"), winner, 200);
        assertTrue(contact.hasNonNull("email"));
        assertFalse(contact.hasNonNull("phone"));
        call(put(claim + "/return"), winner, 403);
        assertEquals("RETURNED", call(put(claim + "/return"), finder, 200).get("itemStatus").asText());
        call(put(claim + "/return"), finder, 409);
        report(finder, false, found, name, "new", 409);
    }
}
