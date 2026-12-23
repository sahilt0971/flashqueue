package com.flashqueue.flashqueue;

import com.flashqueue.flashqueue.Dto.EventResponse;
import com.flashqueue.flashqueue.Entity.Event;
import com.flashqueue.flashqueue.Search.EventSearchService;
import com.flashqueue.flashqueue.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EventSearchTest {

    @Test
    void keepsSimilarityOrder() {
        VectorStore store = mock(VectorStore.class);
        EventRepository repository = mock(EventRepository.class);
        when(store.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(doc(3), doc(1)));
        // the database returns them in a different order
        when(repository.findAllById(List.of(3L, 1L)))
                .thenReturn(List.of(event(1), event(3)));

        var results = new EventSearchService(store, repository).search("music", null);

        assertThat(results).extracting(EventResponse::id).containsExactly(3L, 1L);
    }

    private static Document doc(long id) {
        return new Document("event", Map.of("eventId", id));
    }

    private static Event event(long id) {
        return Event.builder().id(id).name("e").venue("v").price(BigDecimal.TEN).build();
    }
}