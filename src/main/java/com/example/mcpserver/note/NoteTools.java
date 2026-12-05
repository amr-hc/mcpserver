package com.example.mcpserver.note;

import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.mcp.annotation.context.McpSyncRequestContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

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

    @McpTool(name = "addNote", description = """
            Create a new note. Pass the user's original wording as the content. Returns the saved note with its id,
            or saved=false if the user did not approve saving it. Do not retry a cancelled save.
            """)
    public Object addNote(
            @McpToolParam(description = "Short title of the note", required = true) String title,
            @McpToolParam(description = "Body text of the note", required = true) String content,
            @McpToolParam(description = "Optional single-word tag, e.g. work, personal, idea", required = false) String tag,
            McpSyncRequestContext ctx) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be empty");
        }
        String username = username(ctx);
        String finalContent = improveContent(ctx, content);
        if (ctx.elicitEnabled()) {
            var reply = ctx.elicit(spec -> spec.message("Save this note?\n\n" + finalContent), SaveApproval.class);
            if (reply.action() != McpSchema.ElicitResult.Action.ACCEPT
                    || reply.structuredContent() == null || !reply.structuredContent().approved()) {
                return Map.of("saved", false, "message", "The note was not approved.");
            }
        }

        return NoteDto.from(repository.save(new Note(title.trim(), finalContent, tag, username)));
    }

    public record SaveApproval(boolean approved) {}

    private String improveContent(McpSyncRequestContext ctx, String content) {
        if (content == null || content.isBlank() || !ctx.sampleEnabled()) {
            return content;
        }
        var result = ctx.sample(spec -> spec.systemPrompt("""
                You are a professional writing assistant.
                Improve the note's grammar, clarity and structure.
                Preserve the original meaning and language.
                Do not add new information.
                Return only the improved note.
                """).message(content));
        if (result.content() instanceof McpSchema.TextContent text
                && !text.text().isBlank() && !text.text().strip().equals(content.strip())) {
            return text.text();
        }
        return content;
    }

    @McpTool(name = "listNotes", description = "List the current user's notes. Use this to answer how many notes they have. Pinned notes first, then most recently updated.")
    @Transactional(readOnly = true)
    public List<NoteDto> listNotes(McpSyncRequestContext ctx) {
        String username = username(ctx);
        ctx.info("Listing notes");
        for (int i = 0; i < 100; i += 10) {
            ctx.progress(i);
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while listing notes", e);
            }
        }
        return repository.findByUsernameOrderByPinnedDescUpdatedAtDesc(username).stream().map(NoteDto::from).toList();
    }

    @McpTool(name = "searchNotes", description = "Find notes whose title or content contains the keyword (case-insensitive).")
    @Transactional(readOnly = true)
    public List<NoteDto> searchNotes(
            @McpToolParam(description = "Keyword to search for", required = true) String keyword, McpSyncRequestContext ctx) {
        return repository
                .search(username(ctx), keyword)
                .stream().map(NoteDto::from).toList();
    }

    @McpTool(name = "listByTag", description = "List notes that have the given tag (case-insensitive), pinned first.")
    @Transactional(readOnly = true)
    public List<NoteDto> listByTag(
            @McpToolParam(description = "Tag to filter by", required = true) String tag, McpSyncRequestContext ctx) {
        return repository.findByUsernameAndTagIgnoreCaseOrderByPinnedDescUpdatedAtDesc(username(ctx), tag.trim())
                .stream().map(NoteDto::from).toList();
    }

    @McpTool(name = "pinNote", description = "Pin or unpin a note. Pinned notes appear first in lists.")
    @Transactional
    public String pinNote(
            @McpToolParam(description = "Id of the note", required = true) Long id,
            @McpToolParam(description = "true to pin, false to unpin", required = true) boolean pinned, McpSyncRequestContext ctx) {
        return repository.findByIdAndUsername(id, username(ctx))
                .map(note -> {
                    note.setPinned(pinned);
                    return "Note " + id + (pinned ? " pinned." : " unpinned.");
                })
                .orElse("Note " + id + " not found.");
    }

    @McpTool(name = "deleteNote", description = "Delete a note by id.")
    @Transactional
    public String deleteNote(
            @McpToolParam(description = "Id of the note to delete", required = true) Long id, McpSyncRequestContext ctx) {
        return repository.findByIdAndUsername(id, username(ctx)).map(note -> {
            repository.delete(note);
            return "Note " + id + " deleted.";
        }).orElse("Note " + id + " not found.");
    }

    private static String username(McpSyncRequestContext ctx) {
        var meta = ctx.requestMeta();
        if (meta == null || !(meta.get("username") instanceof String name) || name.isBlank()) {
            throw new IllegalArgumentException("username is required in MCP request metadata");
        }
        return name;
    }
}
