package com.example.hello_spring.service;

import com.example.hello_spring.model.Message;
import com.example.hello_spring.repository.JdbcMessageRepository;
import com.example.hello_spring.repository.JdbcUserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MessageService {
    
    private final JdbcMessageRepository messageRepository;
    private final JdbcUserRepository userRepository;

    public MessageService(JdbcMessageRepository messageRepository, JdbcUserRepository userRepository) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
    }

    public List<Message> getLatestMessages(int page, int size) {
        validatePaginationParams(page, size);
        return messageRepository.findLatest(page, size);
    }

    public List<Message> getMessagesByAuthor(Long authorId, int page, int size) {
        validatePaginationParams(page, size);
        // Проверяем существование пользователя
        userRepository.findById(authorId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found with id: " + authorId));
        
        return messageRepository.findByAuthorId(authorId, page, size);
    }

    public Message getMessageById(Long id) {
        return messageRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found with id: " + id));
    }

    public Message saveMessage(Message message) {
        // Проверяем существование автора
        userRepository.findById(message.getAuthorId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Author not found with id: " + message.getAuthorId()));
        
        return messageRepository.save(message);
    }

    public List<Message> saveAllMessages(List<Message> messages) {
        // Проверяем всех авторов
        for (Message message : messages) {
            userRepository.findById(message.getAuthorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, 
                    "Author not found with id: " + message.getAuthorId()));
        }
        
        messageRepository.saveAll(messages);
        return messages;
    }

    public void deleteMessage(Long id) {
        if (!messageRepository.findById(id).isPresent()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found with id: " + id);
        }
        messageRepository.deleteById(id);
    }

    public long getTotalCount() {
        return messageRepository.count();
    }

    public long getCountByAuthor(Long authorId) {
        return messageRepository.countByAuthorId(authorId);
    }

    private void validatePaginationParams(int page, int size) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative");
        }
        if (size <= 0 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Size must be between 1 and 100");
        }
    }
}