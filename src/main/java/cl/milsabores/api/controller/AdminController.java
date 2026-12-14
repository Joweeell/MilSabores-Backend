package cl.milsabores.api.controller;

import cl.milsabores.api.dto.ApiDtos.CategoryResponse;
import cl.milsabores.api.dto.ApiDtos.DashboardResponse;
import cl.milsabores.api.dto.ApiDtos.UserResponse;
import cl.milsabores.api.dto.ApiDtos.UserUpdateRequest;
import cl.milsabores.api.dto.AdminUserDtos.UserRequest;
import cl.milsabores.api.dto.AdminUserDtos.UserDetail;

import cl.milsabores.api.service.StoreService;
import cl.milsabores.api.service.AdminUserService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final StoreService store;
    private final AdminUserService adminUsers;

    public AdminController(StoreService store, AdminUserService adminUsers) {
        this.store = store;
        this.adminUsers = adminUsers;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return store.dashboard();
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return store.listCategories();
    }

    @GetMapping("/users")
    public List<UserDetail> users() {
        return adminUsers.list();
    }

    @GetMapping("/users/{id}")
    public UserDetail user(@PathVariable Long id) {
        return adminUsers.get(id);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDetail createUser(@Valid @RequestBody UserRequest request) {
        return adminUsers.create(request);
    }

    @PutMapping("/users/{id}/profile")
    public UserDetail updateProfile(
            @PathVariable Long id,
            @Valid @RequestBody UserRequest request,
            Authentication actor) {
        return adminUsers.update(id, request, actor.getName());
    }

    @PutMapping("/users/{id}")
    public UserResponse updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateRequest request,
            Authentication actor) {
        return store.updateUser(id, request, actor.getName());
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disableUser(@PathVariable Long id, Authentication actor) {
        store.disableUser(id, actor.getName());
    }
}