package com.animelist.service.impl;

import com.animelist.dto.request.PersonForm;
import com.animelist.model.Author;
import com.animelist.model.PartialDate;
import com.animelist.repository.AuthorRepository;
import com.animelist.repository.CommentRepository;
import com.animelist.service.AuthorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.function.BiConsumer;
import java.util.function.Function;

@Service
@Transactional
public class AuthorServiceImpl extends NamedEntityServiceImpl<Author, PersonForm>
        implements AuthorService {
    private final CommentRepository commentRepository;

    public AuthorServiceImpl(AuthorRepository repository, CommentRepository commentRepository) {
        super(repository, Author::new, PersonForm::new);
        this.commentRepository = commentRepository;
    }

    @Override
    protected void showDetails(Author person, PersonForm form) {
        form.setDescription(person.getDescription());
        form.setBirthDate(typed(person.getBirthDate()));
        form.setDeathDate(typed(person.getDeathDate()));
        form.setActiveFrom(person.getActiveFrom());
        form.setActiveTo(person.getActiveTo());
    }

    @Override
    protected void saveDetails(PersonForm form, Author person) {
        String description = form.getDescription();
        person.setDescription(description == null || description.isBlank()
                ? null : description.strip());
        person.setBirthDate(form.parsedBirthDate());
        person.setDeathDate(form.parsedDeathDate());
        person.setActiveFrom(form.getActiveFrom());
        person.setActiveTo(form.getActiveTo());
    }

    @Override
    protected void mergeDetails(Author duplicate, Author main) {
        fillGap(duplicate, main, Author::getDescription, Author::setDescription);
        fillGap(duplicate, main, Author::getBirthDate, Author::setBirthDate);
        fillGap(duplicate, main, Author::getDeathDate, Author::setDeathDate);
        // The years go together: mixed from two records they could end before they start.
        if (main.getActiveFrom() == null && main.getActiveTo() == null) {
            main.setActiveFrom(duplicate.getActiveFrom());
            main.setActiveTo(duplicate.getActiveTo());
        }
        commentRepository.movePersonComments(duplicate.getId(), main.getId());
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
