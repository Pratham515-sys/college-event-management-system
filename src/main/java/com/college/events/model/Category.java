package com.college.events.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true)
    private String name;

    private String description;

    // Hidden from JSON to avoid infinite recursion (Category -> Event -> Category ...).
    // No cascade: deleting a category must never silently delete its events.
    @JsonIgnore
    @OneToMany(mappedBy = "category")
    private List<Event> events;

    public Category() {}

    public Category(Long id, String name, String description, List<Event> events) {
        this.id = id; this.name = name; this.description = description; this.events = events;
    }

    public static CategoryBuilder builder() { return new CategoryBuilder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<Event> getEvents() { return events; }
    public void setEvents(List<Event> events) { this.events = events; }

    public static class CategoryBuilder {
        private Long id;
        private String name;
        private String description;

        public CategoryBuilder id(Long id) { this.id = id; return this; }
        public CategoryBuilder name(String name) { this.name = name; return this; }
        public CategoryBuilder description(String description) { this.description = description; return this; }
        public Category build() {
            Category c = new Category();
            c.id = id; c.name = name; c.description = description;
            return c;
        }
    }
}
