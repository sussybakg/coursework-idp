package org.coursework.user.entity;

import jakarta.persistence.*;
import lombok.*;
import org.coursework.user.enums.Role;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE)
    @Column(nullable = false)
    private long id;
    @Column(unique = true, nullable = false)
    private String username;
    @Column(nullable = false)
    private String hashedPassword;
    @Enumerated(EnumType.STRING)
    @Setter
    @Column(nullable = false)
    private Role role;

    @Builder
    public User(String username, String hashedPassword, Role role) {
        this.username = username;
        this.hashedPassword = hashedPassword;
        this.role = role;
    }
}
