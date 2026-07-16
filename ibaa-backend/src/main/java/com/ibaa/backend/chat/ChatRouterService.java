package com.ibaa.backend.chat;

import com.ibaa.backend.dto.response.AskResponse;
import com.ibaa.backend.editor.TurkishEditorService;
import com.ibaa.backend.rag.pipeline.RagService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatRouterService {

    private final ChatIntentDetector chatIntentDetector;
    private final TurkishEditorService turkishEditorService;
    private final RagService ragService;

    public AskResponse ask(String question) {
        if (question == null || question.isBlank()) {
            throw new RuntimeException("Soru boş olamaz.");
        }

        ChatIntent intent =
                chatIntentDetector.detectIntent(question);

        System.out.println("Intent = " + intent);

        return switch (intent) {
            case SPELLING -> {
                System.out.println("SPELLING MODE");

                yield turkishEditorService.spelling(question);
            }

            case REWRITE -> {
                System.out.println("REWRITE MODE");

                yield turkishEditorService.rewrite(question);
            }

            case RAG -> {
                System.out.println("RAG MODE");

                yield ragService.ask(question);
            }
        };
    }
}