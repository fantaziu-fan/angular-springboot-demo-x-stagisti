package com.trivia.features.categories;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Represents a trivia category.
 *
 * No @GeneratedValue: IDs come from the Open Trivia DB source (explicit values
 * in seed.json, range 9–32 with gaps). The DatabaseSeeder inserts them as-is.
 */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    // --- JPA requires a no-arg constructor ---

    public Category() {}

    public Category(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    // --- Getters / Setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
