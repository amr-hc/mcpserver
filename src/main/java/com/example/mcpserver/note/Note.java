package com.example.mcpserver.note;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "notes")
@Getter
@Setter
@NoArgsConstructor
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    // Plain VARCHAR (not @Lob/CLOB) so case-insensitive LIKE search works on it.
    @Column(length = 10_000)
    private String content;

    private String tag;

    private String username;

    private boolean pinned;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public Note(String title, String content, String tag, String username) {
        this.username = username;
        this.title = title;
        this.content = content;
        setTag(tag);
    }

    public void setTag(String tag) {
        this.tag = (tag == null || tag.isBlank()) ? null : tag.trim().toLowerCase();
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
