package cl.milsabores.api.service;

import cl.milsabores.api.dto.ContactRequest;
import cl.milsabores.api.model.ContactMessage;
import cl.milsabores.api.repository.ContactMessageRepository;
import cl.milsabores.api.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ContactService {

    private final ContactMessageRepository repository;

    public ContactService(ContactMessageRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ContactMessage create(ContactRequest request) {

        if (request.message().trim().length() < 10) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "El mensaje debe tener al menos 10 caracteres."
            );
        }

        return repository.save(new ContactMessage(
            request.name().trim(),
            request.email().trim(),
            request.message().trim()
        ));
    }

    @Transactional(readOnly = true)
    public List<ContactMessage> list() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public ContactMessage review(Long id) {
        ContactMessage message = repository.findById(id)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND, "Mensaje no encontrado."
            ));

        message.markReviewed();
        return message;
    }
}