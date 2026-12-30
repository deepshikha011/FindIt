
package com.findit.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.findit.dto.ClaimRequest;
import com.findit.dto.ClaimResponse;
import com.findit.dto.ContactShareResponse;
import com.findit.service.ClaimContactService;
import com.findit.service.ClaimService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;
    private final ClaimContactService claimContactService;

    public ClaimController(
            ClaimService claimService,
            ClaimContactService claimContactService) {

        this.claimService = claimService;
        this.claimContactService = claimContactService;
    }

    // Submit a claim
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ClaimResponse> submitClaim(
            @Valid @RequestBody ClaimRequest request) {

        ClaimResponse response = claimService.submitClaim(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get claims received by the logged-in finder
    @GetMapping("/received")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<List<ClaimResponse>> getReceivedClaims() {

        List<ClaimResponse> claims = claimService.getReceivedClaims();

        return ResponseEntity.ok(claims);
    }

    // Approve a claim
    @PutMapping("/{claimId}/approve")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ClaimResponse> approveClaim(
            @PathVariable Long claimId) {

        ClaimResponse response = claimService.approveClaim(claimId);

        return ResponseEntity.ok(response);
    }

    // Reject a claim
    @PutMapping("/{claimId}/reject")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ClaimResponse> rejectClaim(
            @PathVariable Long claimId) {

        ClaimResponse response = claimService.rejectClaim(claimId);

        return ResponseEntity.ok(response);
    }

    // Get finder's contact details after approval
    @GetMapping("/{claimId}/contact")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ContactShareResponse> getFinderContact(
            @PathVariable Long claimId) {

        ContactShareResponse response =
                claimContactService.getFinderContact(claimId);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{claimId}/return")
    @PreAuthorize("hasRole('USER')")
    public ClaimResponse markReturned(@PathVariable Long claimId) {
        return claimService.markReturned(claimId);
    }

    @GetMapping("/submitted")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<List<ClaimResponse>> getSubmittedClaims() {
        return ResponseEntity.ok(claimService.getSubmittedClaims());
    }
}
