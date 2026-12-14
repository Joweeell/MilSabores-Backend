package cl.milsabores.api.controller;

import cl.milsabores.api.dto.ContactRequest;
import cl.milsabores.api.model.ContactMessage;
import cl.milsabores.api.service.ContactService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
public class ContactController {

    private final ContactService service;

    public ContactController(ContactService service) {
        this.service = service;
    }

    @PostMapping("/api/contact")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(
            @Valid @RequestBody ContactRequest request) {

        ContactMessage saved = service.create(request);

        return Map.of(
            "id", saved.getId(),
            "message", "Mensaje recibido correctamente."
        );
    }

    @GetMapping("/api/admin/messages")
    public List<ContactMessage> list() {
        return service.list();
    }

    @PutMapping("/api/admin/messages/{id}/review")
    public ContactMessage review(@PathVariable Long id) {
        return service.review(id);
    }
}