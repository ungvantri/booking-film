package com.example.booking_film.repository.impl;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import com.example.booking_film.document.MovieDocument;
import com.example.booking_film.enums.MovieStatus;
import com.example.booking_film.repository.custom.MovieSearchRepositoryCustom;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Repository;

import java.util.List;

@RequiredArgsConstructor
@Repository
public class MovieSearchRepositoryCustomImpl implements MovieSearchRepositoryCustom {

    private final ElasticsearchOperations elasticsearchOperations;

    @Override
    public Page<MovieDocument> searchMovies(String search, MovieStatus status, int page, int size, String sortBy, String direction) {
        boolean hasSearch = search != null && !search.isBlank();
        BoolQuery.Builder boolBuilder = new BoolQuery.Builder();
        if (hasSearch) {
            boolBuilder.must(m -> m.multiMatch(mm -> mm
                    .query(search)
                    .fields("title^3", "director^2", "cast^2", "genreNames^2", "description")
                    .fuzziness("AUTO")
                    .operator(Operator.Or)
            ));
        } else {
            boolBuilder.must(m -> m.matchAll(ma -> ma));
        }

        if (status != null) {
            boolBuilder.filter(f -> f.term(t -> t
                    .field("status")
                    .value(status.name())
            ));
        }
        // Dùng sort cho các field title, releaseDate, rating, duration, createdAt
        sortBy = "title".equals(sortBy) ? "title.keyword" : sortBy;
        Sort.Direction sortDirection = "ASC".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = hasSearch
                ? Sort.by(Sort.Order.desc("_score"), new Sort.Order(sortDirection, sortBy))
                : Sort.by(sortDirection, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q.bool(boolBuilder.build()))
                .withPageable(pageable)
                .build();
        SearchHits<MovieDocument> searchHits = elasticsearchOperations.search(query, MovieDocument.class);
        List<MovieDocument> content = searchHits.getSearchHits()
                .stream()
                .map(SearchHit::getContent)
                .toList();
        return new PageImpl<>(content, pageable, searchHits.getTotalHits());
    }
}
