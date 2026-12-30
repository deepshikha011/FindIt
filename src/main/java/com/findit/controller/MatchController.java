
package com.findit.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.findit.dto.MatchResponse;
import com.findit.service.MatchService;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/my-matches")
    public ResponseEntity<List<MatchResponse>> getMyMatches() {

        List<MatchResponse> matches = matchService.getMyMatches();

        return ResponseEntity.ok(matches);
    }
}
