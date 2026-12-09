package com.example.booking_film;

import com.example.booking_film.repository.MovieSearchRepository;
import com.example.booking_film.service.MovieService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@Slf4j
@SpringBootApplication
@EnableScheduling
public class BookingFilmApplication {

	public static void main(String[] args) {
		SpringApplication.run(BookingFilmApplication.class, args);
	}

	@Bean
	@ConditionalOnProperty(name = "app.elasticsearch.sync-on-startup", havingValue = "true", matchIfMissing = true)
	ApplicationRunner initElasticsearchMovies(MovieSearchRepository movieSearchRepository, MovieService movieService) {
		return args -> {
			try {
				if (movieSearchRepository.count() == 0) {
					long synced = movieService.reindexAllMovies();
					log.info("Initial sync hoàn tất: đã nạp {} phim vào Elasticsearch.", synced);
				}
			} catch (Exception ex) {
				log.error("Lỗi khi chạy initial sync Elasticsearch lúc khởi động: {}", ex.getMessage(), ex);
			}
		};
	}

}
