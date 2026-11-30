package com.example.mimimimetr.controllers;

import com.example.mimimimetr.dto.CatDto;
import com.example.mimimimetr.dto.PairDto;
import com.example.mimimimetr.dto.VoteRequest;
import com.example.mimimimetr.services.CatService;
import com.example.mimimimetr.services.VotingService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class ApiCatController {

    private final VotingService votingService;
    private final CatService catService;

    public ApiCatController(VotingService votingService, CatService catService) {
        this.votingService = votingService;
        this.catService = catService;
    }

    @GetMapping("/pair")
    public PairDto pair(Authentication authentication) {
        return votingService.getPair(authentication.getName());
    }

    @PostMapping("/votes")
    public PairDto vote(@RequestBody VoteRequest request, Authentication authentication) {
        return votingService.vote(authentication.getName(), request.getCatId());
    }

    @GetMapping("/top")
    public List<CatDto> top() {
        return catService.getTop10().stream()
                .map(CatDto::from)
                .collect(Collectors.toList());
    }

    @PostMapping("/restart")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restart(Authentication authentication) {
        votingService.restart(authentication.getName());
    }
}
