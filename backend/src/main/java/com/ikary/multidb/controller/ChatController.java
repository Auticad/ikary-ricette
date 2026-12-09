package com.ikary.multidb.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ikary.multidb.chat.ChatService;
import com.ikary.multidb.dto.ChatReplyDto;
import com.ikary.multidb.dto.ChatRequest;
import com.ikary.multidb.dto.ChatStatusDto;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

/**
 * Chatbot "Cosa cucino oggi?" (USER e ADMIN, vedi SecurityConfig).
 *  - GET    /api/chat/status : chatbot attivo? messaggi rimasti oggi
 *  - POST   /api/chat        : {"message": "..."} -> risposta + ricette citate
 *  - DELETE /api/chat        : nuova conversazione (cancella la memoria)
 *
 * La conversazione è legata a utente + sessione: due schede dello stesso utente condividono
 * la memoria, due utenti non la condividono mai. L'id è calcolato sul server, non arriva dal client.
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/status")
    public ChatStatusDto status(Authentication authentication) {
        return chatService.status(authentication.getName());
    }

    @PostMapping
    public ChatReplyDto ask(@Valid @RequestBody ChatRequest request, Authentication authentication,
                            HttpSession session) {
        return chatService.ask(authentication.getName(), conversationId(authentication, session), request.message());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(Authentication authentication, HttpSession session) {
        chatService.reset(conversationId(authentication, session));
    }

    private static String conversationId(Authentication authentication, HttpSession session) {
        return authentication.getName() + ":" + session.getId();
    }
}
