package com.example.booking_film.consumer;

import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import com.example.booking_film.customexception.NonRetryableSyncException;
import com.example.booking_film.document.MovieDocument;
import com.example.booking_film.dto.event.MovieSyncPayload;
import com.example.booking_film.entity.Movie;
import com.example.booking_film.mapper.MovieMapper;
import com.example.booking_film.repository.MovieRepository;
import com.example.booking_film.repository.MovieSearchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.dao.NonTransientDataAccessException;
import org.springframework.data.mapping.MappingException;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MovieSyncConsumer {

    private final MovieRepository movieRepository;
    private final MovieSearchRepository movieSearchRepository;
    private final MovieMapper movieMapper;
    private final CacheManager cacheManager;

    @RetryableTopic(
            attempts = "4",
            backOff = @BackOff(delay = 5000, multiplier = 2.0, maxDelay = 60000),
            numPartitions = "3",
            replicationFactor = "3",
            traversingCauses = "true",
            exclude = {
                    DeserializationException.class,
                    IllegalArgumentException.class,
                    NullPointerException.class,
                    NonTransientDataAccessException.class,
                    MappingException.class,
                    NonRetryableSyncException.class
            }
    )
    @KafkaListener(
            topics = "${app.kafka.topics.movie-sync}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(MovieSyncPayload payload) {
        if (payload == null || payload.getMovieId() == null || payload.getAction() == null) {
            throw new NonRetryableSyncException("Payload đồng bộ phim không hợp lệ: " + payload);
        }

        Long movieId = payload.getMovieId();

        try {
            switch (payload.getAction()) {
                case UPSERT -> handleUpsert(movieId);
                case DELETE -> movieSearchRepository.deleteById(movieId);
            }
            evictMovieSearchCache();
        } catch (RuntimeException ex) {
            if (isNonRetryableElasticsearch4xx(ex)) {
                throw new NonRetryableSyncException(
                        "Lỗi Elasticsearch 4xx không thể retry cho movieId=" + movieId, ex);
            }
            throw ex;
        }
    }

    private void handleUpsert(Long movieId) {
        Optional<Movie> optionalMovie = movieRepository.findByIdWithGenres(movieId);
        if (optionalMovie.isEmpty()) {
            return;
        }
        MovieDocument document = movieMapper.toDocument(optionalMovie.get());
        movieSearchRepository.save(document);
    }

    private boolean isNonRetryableElasticsearch4xx(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ElasticsearchException esEx) {
                int status = esEx.status();
                return status >= 400 && status < 500 && status != 429;
            }
            current = current.getCause();
        }
        return false;
    }

    private void evictMovieSearchCache() {
        Cache cache = cacheManager.getCache("movies_filter");
        if (cache != null) {
            cache.clear();
        }
    }
}
