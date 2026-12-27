package com.animelist.service.impl;

import com.animelist.dto.request.NameForm;
import com.animelist.exception.NotFoundException;
import com.animelist.lib.NameMatcher;
import com.animelist.model.NamedEntity;
import com.animelist.repository.ImageRepository;
import com.animelist.repository.NamedEntityRepository;
import com.animelist.service.NamedEntityService;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;

/**
 * Compares names in memory: there are hundreds of records, and the rules for spelling
 * variants are easier to express in Java than in SQL.
 * Transactional here too: the annotation on a subclass does not cover inherited methods.
 */
@AllArgsConstructor
@Transactional
public abstract class NamedEntityServiceImpl<T extends NamedEntity, F extends NameForm>
        implements NamedEntityService<T, F> {
    private final NamedEntityRepository<T> repository;
    private final ImageRepository imageRepository;
    private final Supplier<T> constructor;
    private final Supplier<F> formConstructor;

    @Override
    public T add(T entity) {
        return repository.save(entity);
    }

    @Override
    public T get(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new NotFoundException("No person or studio with ID: " + id));
    }

    @Override
    public Optional<T> find(Long id) {
        return repository.findById(id);
    }

    @Override
    public F newForm() {
        return formConstructor.get();
    }

    @Override
    public F getForm(Long id) {
        T entity = get(id);
        F form = newForm();
        form.setName(entity.getName());
        form.setAliases(String.join("\n", entity.getAliases()));
        showDetails(entity, form);
        return form;
    }

    @Override
    public List<T> search(String query) {
        List<T> all = repository.findAll(Sort.by("name", "id"));
        if (query == null || query.isBlank()) {
            return all;
        }
        record Match<E>(E entity, int rank) {
        }
        return all.stream()
                .map(entity -> new Match<>(entity, names(entity)
                        .mapToInt(name -> NameMatcher.rank(query, name)).min().orElseThrow()))
                .filter(match -> match.rank() < NameMatcher.NO_MATCH)
                .sorted(Comparator.comparingInt(Match::rank))
                .map(Match::entity).toList();
    }

    @Override
    public List<T> findSimilar(Long id, NameForm form) {
        List<String> typed = Stream.concat(Stream.of(form.getName()), form.aliasList().stream())
                .toList();
        return others(id).filter(entity -> names(entity).anyMatch(name ->
                typed.stream().anyMatch(other -> NameMatcher.isSimilar(name, other)))).toList();
    }

    @Override
    public boolean isNameTaken(Long id, String name) {
        return others(id).anyMatch(entity -> entity.getName().equalsIgnoreCase(name.strip()));
    }

    @Override
    public T save(Long id, F form) {
        T entity = id == null ? constructor.get() : get(id);
        entity.setName(form.getName().strip());
        entity.setAliases(new ArrayList<>(form.aliasList()));
        saveDetails(form, entity);
        T saved = repository.save(entity);
        if (form.isWithWorks()) {
            saveWorks(form, saved);
        }
        return saved;
    }

    @Override
    public void merge(Long duplicateId, Long mainId) {
        if (Objects.equals(duplicateId, mainId)) {
            throw new IllegalArgumentException("Can't merge a record with itself: " + mainId);
        }
        T duplicate = get(duplicateId);
        T main = get(mainId);
        List<String> aliases = new ArrayList<>(main.getAliases());
        names(duplicate).filter(name -> !name.equalsIgnoreCase(main.getName())
                && aliases.stream().noneMatch(name::equalsIgnoreCase)).forEach(aliases::add);
        main.setAliases(aliases);
        if (main.getImageId() == null) {
            Long imageId = duplicate.getImageId();
            duplicate.setImageId(null);
            // One picture can't belong to two records even for a moment.
            repository.saveAndFlush(duplicate);
            main.setImageId(imageId);
        }
        mergeDetails(duplicate, main);
        repository.copyWorks(duplicateId, mainId);
        remove(duplicateId);
    }

    @Override
    public void setHidden(Long id, boolean hidden) {
        get(id).setHidden(hidden);
    }

    @Override
    public List<T> findVisible() {
        return repository.findAllByHiddenFalseOrderByNameAscIdAsc();
    }

    @Override
    public List<T> findHidden() {
        return repository.findAllByHiddenTrueOrderByNameAscIdAsc();
    }

    @Override
    public boolean isHidden(Long id) {
        return repository.existsByIdAndHiddenTrue(id);
    }

    @Override
    public void delete(Long id) {
        if (!get(id).isHidden()) {
            throw new NotFoundException("Only a hidden record can be deleted, ID: " + id);
        }
        remove(id);
    }

    private void remove(Long id) {
        Long imageId = get(id).getImageId();
        repository.deleteWorks(id);
        repository.deleteById(id);
        if (imageId != null) {
            imageRepository.deleteById(imageId);
        }
    }

    /** Copies fields that only this kind of record has from the entity to the form. */
    protected void showDetails(T entity, F form) {
    }

    /** The reverse of {@link #showDetails}. */
    protected void saveDetails(F form, T entity) {
    }

    /** Links the entity to the titles from the form. */
    protected void saveWorks(F form, T entity) {
    }

    /** Moves everything except names and works from the duplicate to the main record. */
    protected void mergeDetails(T duplicate, T main) {
    }

    private Stream<T> others(Long id) {
        return repository.findAll(Sort.by("name", "id")).stream()
                .filter(entity -> !entity.getId().equals(id));
    }

    private Stream<String> names(T entity) {
        return Stream.concat(Stream.of(entity.getName()), entity.getAliases().stream());
    }
}
