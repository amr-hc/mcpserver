package com.example.mcpserver.note;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.mcp.annotation.context.McpSyncRequestContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * MCP tools for a simple personal notes store. Each method annotated with
 * {@link McpTool} is discovered by the Spring AI MCP server and exposed to clients.
 */
@Service
public class NoteTools {

    private final NoteRepository repository;

    public NoteTools(NoteRepository repository) {
        this.repository = repository;
    }

    @McpTool(name = "addNote", description = "Create a new note. Returns the saved note with its id.")
    @Transactional
    public NoteDto addNote(
            @McpToolParam(description = "Short title of the note", required = true) String title,
            @McpToolParam(description = "Body text of the note", required = true) String content,
            @McpToolParam(description = "Optional single-word tag, e.g. work, personal, idea", required = false) String tag,
            McpSyncRequestContext ctx) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be empty");
        }
        ctx.info("Going to create new ticket");
        Note saved = repository.save(new Note(title.trim(), content, tag));
        return NoteDto.from(saved);
    }

    @McpTool(name = "listNotes", description = "List all notes, pinned notes first, then most recently updated.")
    @Transactional(readOnly = true)
    public List<NoteDto> listNotes(McpSyncRequestContext ctx) {
        ctx.info("Going to Get Listtttt ticket");
        return repository.findAllByOrderByPinnedDescUpdatedAtDesc().stream().map(NoteDto::from).toList();
    }

    @McpTool(name = "searchNotes", description = "Find notes whose title or content contains the keyword (case-insensitive).")
    @Transactional(readOnly = true)
    public List<NoteDto> searchNotes(
            @McpToolParam(description = "Keyword to search for", required = true) String keyword) {
        return repository
                .findByTitleContainingIgnoreCaseOrContentContainingIgnoreCaseOrderByPinnedDescUpdatedAtDesc(keyword, keyword)
                .stream().map(NoteDto::from).toList();
    }

    @McpTool(name = "listByTag", description = "List notes that have the given tag (case-insensitive), pinned first.")
    @Transactional(readOnly = true)
    public List<NoteDto> listByTag(
            @McpToolParam(description = "Tag to filter by", required = true) String tag) {
        return repository.findByTagIgnoreCaseOrderByPinnedDescUpdatedAtDesc(tag.trim())
                .stream().map(NoteDto::from).toList();
    }

    @McpTool(name = "pinNote", description = "Pin or unpin a note. Pinned notes appear first in lists.")
    @Transactional
    public String pinNote(
            @McpToolParam(description = "Id of the note", required = true) Long id,
            @McpToolParam(description = "true to pin, false to unpin", required = true) boolean pinned) {
        return repository.findById(id)
                .map(note -> {
                    note.setPinned(pinned);
                    return "Note " + id + (pinned ? " pinned." : " unpinned.");
                })
                .orElse("Note " + id + " not found.");
    }

    @McpTool(name = "deleteNote", description = "Delete a note by id.")
    @Transactional
    public String deleteNote(
            @McpToolParam(description = "Id of the note to delete", required = true) Long id) {
        if (!repository.existsById(id)) {
            return "Note " + id + " not found.";
        }
        repository.deleteById(id);
        return "Note " + id + " deleted.";
    }
}
