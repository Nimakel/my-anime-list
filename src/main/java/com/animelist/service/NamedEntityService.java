package com.animelist.service;

import com.animelist.dto.request.NameForm;
import com.animelist.model.NamedEntity;
import java.util.List;
import java.util.Optional;

public interface NamedEntityService<T extends NamedEntity, F extends NameForm> {
    T add(T entity);

    T get(Long id);

    Optional<T> find(Long id);

    F newForm();

    F getForm(Long id);

    /**
     * Everyone in alphabetical order when the query is blank, otherwise the best matches first.
     * Includes hidden records.
     */
    List<T> search(String query);

    /** Records whose name or alias is probably another spelling of one from the form. */
    List<T> findSimilar(Long id, NameForm form);

    boolean isNameTaken(Long id, String name);

    /** Creates a record when id is null. */
    T save(Long id, F form);

    /** Moves the works and names of the duplicate to the main record and deletes the duplicate. */
    void merge(Long duplicateId, Long mainId);

    /** Only administrators see a hidden record. Everything about it stays for its return. */
    void setHidden(Long id, boolean hidden);

    /** Visible records in alphabetical order. */
    List<T> findVisible();

    List<T> findHidden();

    boolean isHidden(Long id);

    /** Deletes a hidden record and its links. A record that is not hidden can't be deleted. */
    void delete(Long id);
}
