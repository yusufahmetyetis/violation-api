package com.yusuf.jwt_demo.user;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// Kullanıcılar yalnızca migration ile eklenir, kod hiçbir alanı değiştirmez: setter yok.
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)   // Hibernate için; kodda new AppUser() kullanılmıyor
public class AppUser {     // Spring'in kendi "User" sınıfıyla karışmasın diye AppUser

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;
    private String password;   // "{bcrypt}$2a$10$..."
    private boolean enabled;
    private String plate;
}
