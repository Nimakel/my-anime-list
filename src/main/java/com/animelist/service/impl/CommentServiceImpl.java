package com.animelist.service.impl;

import com.animelist.exception.NotFoundException;
import com.animelist.model.Comment;
import com.animelist.repository.CommentRepository;
import com.animelist.repository.UserRepository;
import com.animelist.service.AuthorService;
import com.animelist.service.CommentService;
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

    @Override
    public List<Comment> findAllByPersonId(Long personId, boolean withHidden) {
        return commentRepository.findAllByPersonIdOrderByCreatedAtDescIdDesc(personId).stream()
                .filter(comment -> withHidden || !comment.isHidden()).toList();
    }

    @Override
    public Comment addToPerson(Long personId, String login, String text, boolean spoiler) {
        Comment comment = new Comment();
        comment.setPerson(authorService.get(personId));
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
    public Comment setHidden(Long id, boolean hidden) {
        Comment comment = get(id);
        comment.setHidden(hidden);
        return comment;
    }

    private Comment get(Long id) {
        return commentRepository.findById(id).orElseThrow(() ->
                new NotFoundException("No comment with ID: " + id));
    }
}
