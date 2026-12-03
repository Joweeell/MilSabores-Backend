package cl.milsabores.api.controller;

import cl.milsabores.api.dto.ApiDtos.CategoryResponse;
import cl.milsabores.api.dto.ApiDtos.DashboardResponse;
import cl.milsabores.api.dto.ApiDtos.UserResponse;
import cl.milsabores.api.dto.ApiDtos.UserUpdateRequest;
import cl.milsabores.api.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AdminController {
    private final StoreService store;

    public AdminController(StoreService store) {
        this.store = store;
    }

    @GetMapping("/api/admin/dashboard")
    public DashboardResponse dashboard() {
        return store.dashboard();
    }

    @GetMapping("/api/admin/categories")
    public List<CategoryResponse> categories() {
        return store.listCategories();
    }

    @PutMapping("/api/admin/users/{id}")
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request, Authentication actor) {
        return store.updateUser(id, request, actor.getName());
    }

    @GetMapping("/api/admin/users")
    public List<UserResponse> users() {
        return store.listUsers();
    }

    @DeleteMapping("/api/admin/users/{id}")
    public void disableUser(@PathVariable Long id, Authentication actor) {
        store.disableUser(id, actor.getName());
    }
}
