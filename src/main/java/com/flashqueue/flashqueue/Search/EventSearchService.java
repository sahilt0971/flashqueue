package com.flashqueue.flashqueue.Search;

import com.flashqueue.flashqueue.Dto.EventResponse;
import com.flashqueue.flashqueue.Entity.Event;
import com.flashqueue.flashqueue.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EventSearchService {

    private final VectorStore vectorStore;
    private final EventRepository eventRepository;

    public List<EventResponse> search(String query, BigDecimal maxPrice) {
        SearchRequest.Builder request = SearchRequest.builder().query(query).topK(10);
        if (maxPrice != null) {
            request.filterExpression(
                    new FilterExpressionBuilder().lte("price", maxPrice.doubleValue()).build());
        }
        List<Long> ids = vectorStore.similaritySearch(request.build()).stream()
                .map(Document::getMetadata)
                .map(m -> ((Number) m.get("eventId")).longValue())
                .toList();

        // findAllById doesn't keep order, so rebuild it from the ranked ids
        Map<Long, Event> events = eventRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Event::getId, Function.identity()));
        return ids.stream()
                .map(events::get)
                .filter(Objects::nonNull)
                .map(EventResponse::from)
                .toList();
    }
}