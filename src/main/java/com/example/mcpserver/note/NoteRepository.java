package com.example.mcpserver.note;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {

    List<Note> findByUsernameOrderByPinnedDescUpdatedAtDesc(String username);

    Optional<Note> findByIdAndUsername(Long id, String username);

    List<Note> findByUsernameAndTagIgnoreCaseOrderByPinnedDescUpdatedAtDesc(String username, String tag);

    @Query("""
            select n from Note n where n.username = :username
            and (locate(lower(:keyword), lower(n.title)) > 0 or locate(lower(:keyword), lower(n.content)) > 0)
            order by n.pinned desc, n.updatedAt desc
            """)
    List<Note> search(String username, String keyword);
}
