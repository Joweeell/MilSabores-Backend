package cl.milsabores.api.service;

import cl.milsabores.api.dto.ApiDtos.RegisterRequest;
import cl.milsabores.api.dto.ApiDtos.UserResponse;
import cl.milsabores.api.dto.AdminUserDtos.UserRequest;
import cl.milsabores.api.dto.AdminUserDtos.UserDetail;
import cl.milsabores.api.model.Role;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AdminUserService adminUsers;

    public AuthService(AdminUserService adminUsers) {
        this.adminUsers = adminUsers;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {

        UserRequest customer = new UserRequest(
            request.run(),
            request.name(),
            request.lastname(),
            request.email(),
            request.phone(),
            request.birthdate(),
            request.region(),
            request.comuna(),
            request.address(),
            request.password(),
            Role.CUSTOMER,
            true
        );

        UserDetail saved = adminUsers.create(customer);

        return new UserResponse(
            saved.id(),
            saved.name(),
            saved.lastname(),
            saved.email(),
            saved.phone(),
            saved.role(),
            saved.enabled()
        );
    }
}