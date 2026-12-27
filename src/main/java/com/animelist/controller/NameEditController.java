package com.animelist.controller;

import com.animelist.dto.request.NameForm;
import com.animelist.dto.request.RecordExtras;
import com.animelist.model.NamedEntity;
import com.animelist.service.ImageService.Picture;
import com.animelist.service.ImageService.Subject;
import com.animelist.service.ImageService;
import com.animelist.service.NamedEntityService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;

/**
 * Creating, renaming and merging people, heroes and studios. Similar names are shown before saving.
 */
@AllArgsConstructor
public abstract class NameEditController<T extends NamedEntity, F extends NameForm> {
    private static final int SUGGESTIONS = 8;
    private final NamedEntityService<T, F> service;
    private final ImageService imageService;
    private final PictureDrafts drafts;
    private final Section section;

    /** Texts and addresses that differ between the kinds of records. */
    public record Section(String path, String publicPath, String creating,
                          String editing, String nameLabel, String different,
                          String kind) {
        Subject subject() {
            return Subject.valueOf(kind.toUpperCase(Locale.ROOT));
        }
    }

    public record Suggestion(Long id, String name, List<String> aliases) {
    }

    @ModelAttribute("section")
    public Section section() {
        return section;
    }

    @GetMapping("/search")
    @ResponseBody
    public List<Suggestion> search(@RequestParam String q) {
        return q.isBlank() ? List.of() : service.search(q).stream().limit(SUGGESTIONS)
                .map(e -> new Suggestion(e.getId(), e.getName(), e.isHidden()
                        ? Stream.concat(Stream.of("скрыто"), e.getAliases().stream()).toList()
                        : e.getAliases())).toList();
    }

    @GetMapping("/new")
    public String createForm(@RequestParam(required = false) String name, Model model) {
        F form = service.newForm();
        form.setName(name);
        return form(null, form, model);
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") F form, BindingResult errors,
                         @ModelAttribute("extras") RecordExtras extras, HttpSession session,
                         Model model) {
        Picture picture = drafts.read(extras, errors, session);
        if (!isReady(null, form, errors, model)) {
            drafts.keep(picture, extras, session, model);
            return form(null, form, model);
        }
        Long id = service.save(null, form).getId();
        if (picture != null) {
            imageService.save(section.subject(), id, picture);
        }
        if (extras.isHidden()) {
            service.setHidden(id, true);
        }
        drafts.forget(extras, session);
        return "redirect:" + section.publicPath() + id;
    }

    @GetMapping("/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        return form(id, service.getForm(id), model);
    }

    @PostMapping("/{id}")
    public String edit(@PathVariable Long id, @Valid @ModelAttribute("form") F form,
                       BindingResult errors, Model model) {
        if (!isReady(id, form, errors, model)) {
            return form(id, form, model);
        }
        service.save(id, form);
        return "redirect:" + section.publicPath() + id;
    }

    @PostMapping("/{id}/merge")
    public String merge(@PathVariable Long id, @RequestParam(required = false) Long into,
                        Model model) {
        if (into == null || into.equals(id)) {
            model.addAttribute("mergeError", "Выберите из списка другую запись.");
            return editForm(id, model);
        }
        service.merge(id, into);
        return "redirect:" + section.publicPath() + into;
    }

    @PostMapping("/{id}/hidden")
    public String setHidden(@PathVariable Long id, @RequestParam boolean hidden,
                            @RequestParam(defaultValue = "false") boolean list) {
        service.setHidden(id, hidden);
        return "redirect:" + (list ? HiddenController.PATH : section.publicPath() + id);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        service.delete(id);
        return "redirect:" + HiddenController.PATH;
    }

    /** Looks for mistakes, then warns about similar records once. */
    private boolean isReady(Long id, F form, BindingResult errors, Model model) {
        if (!errors.hasErrors() && service.isNameTaken(id, form.getName())) {
            errors.rejectValue("name", "taken", "Такая запись уже есть, "
                    + "возможно, среди скрытых. Если это тёзка, "
                    + "добавьте уточнение в скобках, например «(композитор)».");
        }
        if (errors.hasErrors()) {
            return false;
        }
        if (!form.isDifferent()) {
            List<T> similar = service.findSimilar(id, form);
            if (!similar.isEmpty()) {
                model.addAttribute("similar", similar);
                return false;
            }
        }
        return true;
    }

    private String form(Long id, F form, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("form", form);
        if (id != null) {
            T entity = service.get(id);
            model.addAttribute("illustrated", entity);
            model.addAttribute("imageSource", imageService.getSource(entity));
        } else if (!model.containsAttribute("extras")) {
            model.addAttribute("extras", new RecordExtras());
        }
        addWorks(form, model);
        return "name-form";
    }

    /** Adds what the lists of titles in the form need. */
    protected void addWorks(F form, Model model) {
    }
}
