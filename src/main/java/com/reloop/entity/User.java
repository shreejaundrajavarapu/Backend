package com.reloop.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Entity
@Table(name="users")
public class User {
	 @Id
	    @GeneratedValue(strategy = GenerationType.IDENTITY)
	    private Long id;
	 @Column(nullable = false, length = 100)
	    private String name;
	    @Column(nullable = false, unique = true, length = 150)
	    private String email;
	    @Column(name = "password_hash", nullable = false)
	    private String passwordHash;
	    @Column(name = "created_at", updatable = false)
	    private LocalDateTime createdAt;
	    @Column(name = "updated_at")
	    private LocalDateTime updatedAt;
	    @PrePersist
	    protected void onCreate() {
	        createdAt = LocalDateTime.now();
	        updatedAt = LocalDateTime.now();
	    }
	    @PreUpdate
	    protected void onUpdate() {
	        updatedAt = LocalDateTime.now();
	    }
	}