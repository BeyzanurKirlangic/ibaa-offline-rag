package com.ibaa.backend.controller;

import com.ibaa.backend.dictionary.DictionarySuggestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dictionary")
@RequiredArgsConstructor
public class DictionaryTestController {

    private final DictionarySuggestionService suggestionService;

    @GetMapping("/suggest")
    public List<String> suggest(
            @RequestParam String word
    ) {
        return suggestionService.suggest(word);
    }

    @GetMapping("/best")
    public String best(
            @RequestParam String word
    ) {
        return suggestionService.suggestBest(word);
    }
}