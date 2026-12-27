package com.animelist.service.impl;

import com.animelist.exception.NotFoundException;
import com.animelist.model.Comment;
import com.animelist.repository.CommentRepository;
import com.animelist.repository.UserRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.AuthorService;
import com.animelist.service.CommentService;
import com.animelist.service.HeroService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class CommentServiceImpl implements CommentService {
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final AuthorService authorService;
    private final AnimeService animeService;
    private final HeroService heroService;

    @Override
    public List<Comment> findAllByPersonId(Long personId, boolean withHidden) {
        return visible(commentRepository.findAllByPersonIdOrderByCreatedAtDescIdDesc(personId),
                withHidden);
    }

    @Override
    public List<Comment> findAllByHeroId(Long heroId, boolean withHidden) {
        return visible(commentRepository.findAllByHeroIdOrderByCreatedAtDescIdDesc(heroId),
                withHidden);
    }

    @Override
    public List<Comment> findAllByAnimeId(Long animeId, boolean withHidden) {
        return visible(commentRepository.findAllByAnimeIdOrderByCreatedAtDescIdDesc(animeId),
                withHidden);
    }

    @Override
    public Comment addToPerson(Long personId, String login, String text, boolean spoiler) {
        Comment comment = new Comment();
        comment.setPerson(authorService.get(personId));
        return add(comment, login, text, spoiler);
    }

    @Override
    public Comment addToHero(Long heroId, String login, String text, boolean spoiler) {
        Comment comment = new Comment();
        comment.setHero(heroService.get(heroId));
        return add(comment, login, text, spoiler);
    }

    @Override
    public Comment addToTitle(Long animeId, String login, String text, boolean spoiler) {
        Comment comment = new Comment();
        comment.setAnime(animeService.get(animeId));
        return add(comment, login, text, spoiler);
    }

    private Comment add(Comment comment, String login, String text, boolean spoiler) {
        comment.setUser(userRepository.findByLoginIgnoreCase(login).orElseThrow());
        comment.setText(text.strip());
        comment.setSpoiler(spoiler);
        return commentRepository.save(comment);
    }

    @Override
    public Comment deleteOwn(Long id, String login) {
        Comment comment = get(id);
        if (!comment.getUser().getLogin().equals(login)) {
            throw new NotFoundException("User " + login + " has no comment with ID: " + id);
        }
        commentRepository.delete(comment);
        return comment;
    }

    @Override
    public Comment delete(Long id) {
        Comment comment = get(id);
        commentRepository.delete(comment);
        return comment;
    }

    @Override
    public Comment setHidden(Long id, boolean hidden) {
        Comment comment = get(id);
        comment.setHidden(hidden);
        return comment;
    }

    private List<Comment> visible(List<Comment> comments, boolean withHidden) {
        return comments.stream().filter(comment -> withHidden || !comment.isHidden()).toList();
    }

    private Comment get(Long id) {
        return commentRepository.findById(id).orElseThrow(() ->
                new NotFoundException("No comment with ID: " + id));
    }
}
