package com.yusuf.jwt_demo.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Controllerla yalnızca DTO konuşur; AppUser entitysi bu sınıfın dışına çıkmaz.
@Service
@RequiredArgsConstructor
public class UserService {

    private final AppUserRepository repo;

    @Transactional(readOnly = true)
    public List<UserResponseDto> listAll(){
        return repo.findAll().stream().map(u -> UserResponseDto.from(u, repo.findRoleNames(u.getId())))  // N+1: README'de bilinen not
                .toList();
    }

}
