package com.example.mcpserver.note;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {

    List<Note> findAllByOrderByPinnedDescUpdatedAtDesc();

    List<Note> findByTagIgnoreCaseOrderByPinnedDescUpdatedAtDesc(String tag);

    List<Note> findByTitleContainingIgnoreCaseOrContentContainingIgnoreCaseOrderByPinnedDescUpdatedAtDesc(
            String titleKeyword, String contentKeyword);
}
