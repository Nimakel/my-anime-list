package com.animelist.service.impl;

import com.animelist.dto.request.PersonForm;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.Author;
import com.animelist.model.PartialDate;
import com.animelist.repository.AuthorRepository;
import com.animelist.repository.CommentRepository;
import com.animelist.repository.FavoriteRepository;
import com.animelist.repository.ImageRepository;
import com.animelist.repository.NamedEntityRepository;
import com.animelist.repository.NewsRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class AuthorServiceImpl extends NamedEntityServiceImpl<Author, PersonForm>
        implements AuthorService {
    private final AuthorRepository authorRepository;
    private final CommentRepository commentRepository;
    private final FavoriteRepository favoriteRepository;
    private final NewsRepository newsRepository;
    private final AnimeService animeService;

    public AuthorServiceImpl(AuthorRepository repository, CommentRepository commentRepository,
                             FavoriteRepository favoriteRepository,
                             ImageRepository imageRepository,
                             NewsRepository newsRepository, AnimeService animeService) {
        super(repository, imageRepository, Author::new, PersonForm::new);
        this.authorRepository = repository;
        this.commentRepository = commentRepository;
        this.favoriteRepository = favoriteRepository;
        this.newsRepository = newsRepository;
        this.animeService = animeService;
    }

    @Override
    public Map<Long, AnimeAuthor.Job> getMainJobs() {
        Map<Long, AnimeAuthor.Job> result = new HashMap<>();
        // Ascending, so the most frequent job is put last. A tie goes to the job listed first.
        authorRepository.countJobs().stream()
                .sorted(Comparator.comparingLong(AuthorRepository.JobCount::works)
                        .thenComparing(AuthorRepository.JobCount::job, Comparator.reverseOrder()))
                .forEach(count -> result.put(count.authorId(), count.job()));
        authorRepository.findAllByMainJobIsNotNull()
                .forEach(person -> result.put(person.getId(), person.getMainJob()));
        return result;
    }

    @Override
    public Map<Long, Long> countTitles() {
        return authorRepository.countTitles().stream().collect(Collectors.toMap(
                NamedEntityRepository.TitleCount::id, NamedEntityRepository.TitleCount::titles));
    }

    @Override
    protected void showDetails(Author person, PersonForm form) {
        form.setDescription(person.getDescription());
        form.setMainJob(person.getMainJob());
        form.setBirthDate(typed(person.getBirthDate()));
        form.setDeathDate(typed(person.getDeathDate()));
        form.setActiveFrom(person.getActiveFrom());
        form.setActiveTo(person.getActiveTo());
        animeService.findAllByAuthorId(person.getId()).stream()
                .sorted(Comparator.comparing(Anime::getTitle))
                .forEach(anime -> anime.getAuthors().stream()
                        .filter(link -> link.getAuthor().getId().equals(person.getId()))
                        .forEach(link -> form.getWorks().computeIfAbsent(link.getJob(),
                                job -> new ArrayList<>()).add(anime.getId())));
    }

    @Override
    protected void saveWorks(PersonForm form, Author person) {
        animeService.setWorks(person, form.getWorks());
    }

    @Override
    protected void saveDetails(PersonForm form, Author person) {
        String description = form.getDescription();
        person.setDescription(description == null || description.isBlank()
                ? null : description.strip());
        person.setMainJob(form.getMainJob());
        person.setBirthDate(form.parsedBirthDate());
        person.setDeathDate(form.parsedDeathDate());
        person.setActiveFrom(form.getActiveFrom());
        person.setActiveTo(form.getActiveTo());
    }

    @Override
    protected void mergeDetails(Author duplicate, Author main) {
        fillGap(duplicate, main, Author::getDescription, Author::setDescription);
        fillGap(duplicate, main, Author::getMainJob, Author::setMainJob);
        fillGap(duplicate, main, Author::getBirthDate, Author::setBirthDate);
        fillGap(duplicate, main, Author::getDeathDate, Author::setDeathDate);
        // The years go together: mixed from two records they could end before they start.
        if (main.getActiveFrom() == null && main.getActiveTo() == null) {
            main.setActiveFrom(duplicate.getActiveFrom());
            main.setActiveTo(duplicate.getActiveTo());
        }
        commentRepository.movePersonComments(duplicate.getId(), main.getId());
        favoriteRepository.copyPersonFavorites(duplicate.getId(), main.getId());
        newsRepository.copyPersonNews(duplicate.getId(), main.getId());
    }

    private <V> void fillGap(Author duplicate, Author main, Function<Author, V> getter,
                             BiConsumer<Author, V> setter) {
        if (getter.apply(main) == null) {
            setter.accept(main, getter.apply(duplicate));
        }
    }

    private String typed(PartialDate date) {
        return date == null ? null : date.typed();
    }
}
