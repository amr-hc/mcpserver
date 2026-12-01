package com.example.mcpserver.note;

import java.time.LocalDateTime;

public record NoteDto(
        Long id,
        String title,
        String content,
        String tag,
        boolean pinned,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static NoteDto from(Note note) {
        return new NoteDto(
                note.getId(),
                note.getTitle(),
                note.getContent(),
                note.getTag(),
                note.isPinned(),
                note.getCreatedAt(),
                note.getUpdatedAt());
    }
}
