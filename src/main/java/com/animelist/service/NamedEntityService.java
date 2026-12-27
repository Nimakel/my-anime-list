package com.animelist.service;

import com.animelist.dto.request.NameForm;
import com.animelist.model.NamedEntity;
import java.util.List;

public interface NamedEntityService<T extends NamedEntity, F extends NameForm> {
    T add(T entity);

    T get(Long id);

    F newForm();

    F getForm(Long id);

    /** Everyone in alphabetical order when the query is blank, otherwise the best matches first. */
    List<T> search(String query);

    /** Records whose name or alias is probably another spelling of one from the form. */
    List<T> findSimilar(Long id, NameForm form);

    boolean isNameTaken(Long id, String name);

    /** Creates a record when id is null. */
    T save(Long id, F form);

    /** Moves the works and names of the duplicate to the main record and deletes the duplicate. */
    void merge(Long duplicateId, Long mainId);

    boolean hasWorks(Long id);

    void delete(Long id);
}
