package com.example.booking_film.document;

import com.example.booking_film.enums.AgeRating;
import com.example.booking_film.enums.MovieStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(indexName = "movies")
@Setting(settingPath = "/elasticsearch/movie-settings.json")
public class MovieDocument {

    @Id
    private Long id;

    @MultiField(
            mainField = @Field(
                    type = FieldType.Text,
                    analyzer = "vietnamese_analyzer",
                    searchAnalyzer = "vietnamese_analyzer"
            ),
            otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword)
    )
    private String title;

    @Field(
            type = FieldType.Text,
            analyzer = "vietnamese_analyzer",
            searchAnalyzer = "vietnamese_analyzer"
    )
    private String description;

    @Field(type = FieldType.Integer, index = false)
    private Integer duration;

    @Field(type = FieldType.Keyword, index = false)
    private String posterUrl;

    @Field(type = FieldType.Keyword, index = false)
    private String trailerUrl;

    @Field(type = FieldType.Date, format = DateFormat.date, index = false)
    private LocalDate releaseDate;

    @Field(
            type = FieldType.Text,
            analyzer = "vietnamese_analyzer",
            searchAnalyzer = "vietnamese_analyzer"
    )
    private String director;

    @Field(
            type = FieldType.Text,
            analyzer = "vietnamese_analyzer",
            searchAnalyzer = "vietnamese_analyzer"
    )
    private String cast;

    @Field(type = FieldType.Keyword, index = false)
    private String language;

    @Field(type = FieldType.Keyword, index = false)
    private String subtitle;

    @Field(type = FieldType.Double, index = false)
    private Double rating;

    @Field(type = FieldType.Keyword, index = false)
    private AgeRating ageRating;

    @Field(type = FieldType.Keyword)
    private MovieStatus status;

    @MultiField(
            mainField = @Field(
                    type = FieldType.Text,
                    analyzer = "vietnamese_analyzer",
                    searchAnalyzer = "vietnamese_analyzer"
            ),
            otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword)
    )
    private List<String> genreNames;

    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second_millis, index = false)
    private LocalDateTime createdAt;
}