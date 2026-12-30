package com.findit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.util.Base64;
import java.util.UUID;
import java.security.SecureRandom;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.findit.entity.*;
import com.findit.enums.ClaimStatus;
import com.findit.enums.MatchLevel;
import com.findit.repository.*;
import com.findit.security.JwtService;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:deletion;MODE=PostgreSQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create", "spring.jpa.show-sql=false",
    "cloudinary.cloud-name=unused", "cloudinary.api-key=unused",
    "cloudinary.api-secret=unused", "jina.api.key=unused", "jwt.expiration=600000",
    "logging.level.org.springframework.security=WARN"
})
class ReportDeletionTest {
    @DynamicPropertySource
    static void testKey(DynamicPropertyRegistry properties) {
        String key = Base64.getEncoder().encodeToString(new SecureRandom().generateSeed(32));
        properties.add("jwt.secret", () -> key);
    }

    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired LostItemRepository lostItems;
    @Autowired FoundItemRepository foundItems;
    @Autowired MatchRepository matches;
    @Autowired ClaimRepository claims;
    @Autowired JwtService jwt;
    MockMvc mvc;
    User owner, finder;
    LostItem lost;
    FoundItem found;

    User account() {
        User user = new User();
        user.setFullName("Test user");
        user.setEmail(UUID.randomUUID() + "@example.invalid");
        user.setPassword(UUID.randomUUID().toString());
        return users.save(user);
    }

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        owner = account();
        finder = account();
        lost = new LostItem();
        lost.setItemName("Keys");
        lost.setLocation("Park");
        lost.setUser(owner);
        lost = lostItems.save(lost);
        found = new FoundItem();
        found.setItemName("Keys");
        found.setLocation("Park");
        found.setUser(finder);
        found = foundItems.save(found);
    }

    Match link() {
        Match match = new Match();
        match.setLostItem(lost);
        match.setFoundItem(found);
        match.setMatchLevel(MatchLevel.HIGH);
        match.setSimilarityScore(90);
        return matches.save(match);
    }

    String remove(boolean isLost, User actor, int expected) throws Exception {
        String path = isLost ? "lost/" + lost.getId() : "found/" + found.getId();
        var response = mvc.perform(delete("/api/items/" + path)
                .header("Authorization", "Bearer " + jwt.generateToken(actor)))
                .andReturn().getResponse();
        assertEquals(expected, response.getStatus());
        return response.getContentAsString();
    }

    @Test void unlinkedReports() throws Exception {
        remove(true, owner, 204);
        remove(false, finder, 204);
        remove(false, finder, 404);
    }

    @Test void deleteLostKeepsFound() throws Exception {
        Match match = link();
        remove(true, owner, 204);
        assertFalse(lostItems.existsById(lost.getId()));
        assertFalse(matches.existsById(match.getId()));
        assertTrue(foundItems.existsById(found.getId()));
    }

    @Test void deleteFoundKeepsLost() throws Exception {
        Match match = link();
        remove(false, finder, 204);
        assertFalse(foundItems.existsById(found.getId()));
        assertFalse(matches.existsById(match.getId()));
        assertTrue(lostItems.existsById(lost.getId()));
    }

    @Test void unauthorizedRemovalLeavesMatchIntact() throws Exception {
        Match match = link();
        assertTrue(remove(true, finder, 403).contains("permission"));
        assertTrue(remove(false, owner, 403).contains("permission"));
        assertTrue(matches.existsById(match.getId()));
    }

    @ParameterizedTest
    @EnumSource(ClaimStatus.class)
    void claimHistoryIsPreserved(ClaimStatus status) throws Exception {
        Match match = link();
        Claim claim = new Claim();
        claim.setClaimant(owner);
        claim.setClaimMessage("Distinctive key ring");
        claim.setStatus(status);
        claim.setMatch(match);
        claim = claims.save(claim);
        assertTrue(remove(true, owner, 409).contains("claim history"));
        assertTrue(remove(false, finder, 409).contains("claim history"));
        assertTrue(matches.existsById(match.getId()));
        assertTrue(claims.existsById(claim.getId()));
        assertTrue(lostItems.existsById(lost.getId()));
        assertTrue(foundItems.existsById(found.getId()));
        checkList("submitted", owner);
        checkList("received", finder);
    }

    void checkList(String tab, User actor) throws Exception {
        var response = mvc.perform(get("/api/claims/" + tab)
                .header("Authorization", "Bearer " + jwt.generateToken(actor)))
                .andReturn().getResponse();
        assertEquals(200, response.getStatus());
        assertTrue(response.getContentAsString().contains("Distinctive key ring"));
    }
}

