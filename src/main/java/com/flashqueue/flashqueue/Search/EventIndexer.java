package com.flashqueue.flashqueue.Search;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventIndexer {

    private final VectorStore vectorStore;

    // Runs after the database commit, so a failure here never undoes the save
    @TransactionalEventListener
    public void index(EventSavedEvent e) {
        try {
            // Same event gives the same id, so re-indexing replaces the old entry
            String id = UUID.nameUUIDFromBytes(("event-" + e.id()).getBytes(StandardCharsets.UTF_8)).toString();
            String category = Objects.toString(e.category(), "");
            String city = Objects.toString(e.city(), "");
            String text = "%s. Category: %s. Venue: %s. City: %s. Date: %s."
                    .formatted(e.name(), category, e.venue(), city, e.eventTime());
            vectorStore.add(List.of(new Document(id, text, Map.of(
                    "eventId", e.id(),
                    "price", e.price().doubleValue(),
                    "category", category,
                    "city", city))));
        } catch (RuntimeException ex) {
            log.error("Could not index event {}", e.id(), ex);
        }
    }
}