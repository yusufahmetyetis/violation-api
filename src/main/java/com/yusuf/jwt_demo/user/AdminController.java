package com.yusuf.jwt_demo.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Yönetim işlemleri. **Rol:** ADMIN")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    @GetMapping("/users")
    @Operation(summary = "Kullanıcıları listele", description = "**Rol:** ADMIN")
    public List<UserResponseDto> users(){
        return userService.listAll();
    }
}