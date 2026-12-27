package com.animelist.controller;

import com.animelist.dto.request.CatalogueFilter;
import com.animelist.dto.request.ReviewForm;
import com.animelist.dto.response.ReviewView;
import com.animelist.exception.NotFoundException;
import com.animelist.lib.Access;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.AnimeHero;
import com.animelist.model.Order;
import com.animelist.model.Review;
import com.animelist.model.Studio;
import com.animelist.service.AnimeService;
import com.animelist.service.AppearanceService;
import com.animelist.service.CatalogueService;
import com.animelist.service.CommentService;
import com.animelist.service.FavoriteService;
import com.animelist.service.ImageService;
import com.animelist.service.NewsService;
import com.animelist.service.PersonalListService;
import com.animelist.service.ReviewService;
import com.animelist.service.StudioService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class CatalogueController {
    private static final int SHORT_TOP_SIZE = 5;
    private static final int SHELF_SIZE = 12;
    private static final int WATCHING_SIZE = 3;

    private final AppearanceService appearanceService;
    private final CatalogueService catalogueService;
    private final AnimeService animeService;
    private final PersonalListService listService;
    private final FavoriteService favoriteService;
    private final ImageService imageService;
    private final NewsService newsService;
    private final ReviewService reviewService;
    private final CommentService commentService;
    private final StudioService studioService;

    @GetMapping("/")
    public String catalogue(@ModelAttribute("filter") CatalogueFilter filter,
                            @RequestParam(defaultValue = "1") int page, Authentication principal,
                            Model model) {
        Studio chosen = filter.getStudio() == null ? null
                : studioService.find(filter.getStudio()).orElse(null);
        if (chosen != null && chosen.isHidden() && !Access.isAdmin(principal)) {
            throw new NotFoundException("The studio is hidden: " + chosen.getId());
        }
        Page<Anime> result = catalogueService.find(filter, page);
        model.addAttribute("result", result);
        if (appearanceService.get(principal.getName()).shelves()) {
            // Shelves are for looking around, so a search goes without them.
            if (page <= 1 && filter.isEmpty()) {
                model.addAttribute("watching",
                        listService.getWatching(principal.getName(), WATCHING_SIZE));
                model.addAttribute("top", listService.getTop(SHELF_SIZE));
            }
        } else {
            model.addAttribute("averages", listService.getAverages(
                    result.map(Anime::getId).getContent()));
            model.addAttribute("top", listService.getTop(SHORT_TOP_SIZE));
        }
        model.addAttribute("kinds", Anime.Kind.values());
        model.addAttribute("studios", studioService.findVisible());
        if (chosen != null) {
            model.addAttribute("chosenStudio", chosen);
            model.addAttribute("studioHasNews", newsService.hasStudioNews(chosen.getId()));
            model.addAttribute("imageSource", imageService.getSource(chosen));
        }
        return "catalogue";
    }

    @GetMapping("/top")
    public String top(Model model) {
        model.addAttribute("top", listService.getTop());
        return "top";
    }

    @GetMapping("/anime/{id}")
    public String title(@PathVariable Long id,
                        @RequestParam(required = false) Review.ReviewType reviews,
                        Authentication principal, Model model) {
        Anime anime = animeService.get(id);
        model.addAttribute("rating", listService.getRatingSummary(id));
        model.addAttribute("topPlace", listService.findTopPlace(id).orElse(null));
        model.addAttribute("score", listService.findScore(principal.getName(), id).orElse(null));
        model.addAttribute("entry", listService.findEntry(principal.getName(), id).orElse(null));
        model.addAttribute("favorite",
                favoriteService.isFavoriteTitle(principal.getName(), id));
        model.addAttribute("statuses", Order.ListStatus.values());
        model.addAttribute("maxNoteLength", PersonalListService.MAX_NOTE_LENGTH);
        model.addAttribute("anime", anime);
        model.addAttribute("imageSource", imageService.getSource(anime));
        addReviews(id, reviews, principal, model);
        model.addAttribute("comments",
                commentService.findAllByAnimeId(id, Access.isAdmin(principal)));
        model.addAttribute("studios", anime.getStudios().stream()
                .filter(studio -> !studio.isHidden())
                .sorted(Comparator.comparing(Studio::getName)).toList());
        model.addAttribute("authors", anime.getAuthors().stream()
                .filter(link -> !link.getAuthor().isHidden())
                .sorted(Comparator.comparing(a -> a.getAuthor().getName()))
                .collect(Collectors.groupingBy(AnimeAuthor::getJob, TreeMap::new,
                        Collectors.mapping(AnimeAuthor::getAuthor, Collectors.toList()))));
        model.addAttribute("heroes", anime.getHeroes().stream()
                .filter(link -> !link.getHero().isHidden())
                .sorted(Comparator.comparing(h -> h.getHero().getName()))
                .collect(Collectors.groupingBy(AnimeHero::getRole, TreeMap::new,
                        Collectors.mapping(AnimeHero::getHero, Collectors.toList()))));
        model.addAttribute("seasons", anime.getSeries() == null ? List.of()
                : animeService.findAllBySeriesId(anime.getSeries().getId()).stream()
                        .filter(season -> !season.isHidden() || season.getId().equals(id)).toList());
        return "anime";
    }

    private void addReviews(Long id, Review.ReviewType type, Authentication user, Model model) {
        List<ReviewView> all = reviewService.findAllByAnimeId(id, Access.isAdmin(user));
        model.addAttribute("reviewTypes", Review.ReviewType.values());
        model.addAttribute("reviewType", type);
        model.addAttribute("reviewCounts", all.stream()
                .collect(Collectors.groupingBy(view -> view.review().getType(),
                        Collectors.counting())));
        model.addAttribute("reviewTotal", all.size());
        model.addAttribute("reviews", all.stream()
                .filter(view -> type == null || view.review().getType() == type).toList());
        Review own = reviewService.findOwn(user.getName(), id).orElse(null);
        model.addAttribute("ownReview", own);
        // After a mistake the text the user sent is still here.
        if (!model.containsAttribute("reviewDraft")) {
            model.addAttribute("reviewDraft", own == null ? new ReviewForm() : new ReviewForm(own));
        }
        model.addAttribute("minReviewLength", ReviewService.MIN_LENGTH);
        model.addAttribute("maxReviewLength", ReviewService.MAX_LENGTH);
        model.addAttribute("maxReviewTitleLength", ReviewService.MAX_TITLE_LENGTH);
    }
}
