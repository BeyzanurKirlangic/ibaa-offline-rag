package com.ibaa.backend.controller;

import com.ibaa.backend.dto.request.AskRequest;
import com.ibaa.backend.dto.response.AskResponse;
import com.ibaa.backend.chat.ChatRouterService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ChatController {

    private final ChatRouterService chatRouterService;

    @PostMapping("/ask")
    public AskResponse ask(@RequestBody AskRequest request) {
        return chatRouterService.ask(request.getQuestion());
    }
}